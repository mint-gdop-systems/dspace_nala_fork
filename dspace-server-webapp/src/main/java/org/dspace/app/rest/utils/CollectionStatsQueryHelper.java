package org.dspace.app.rest.utils;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.dspace.core.Context;
import org.dspace.core.HibernateDBConnection;
import org.hibernate.Session;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Helper that runs optimised native SQL queries for page-count aggregation
 * across a collection, avoiding per-item N+1 bundle/bitstream iteration.
 *
 * Bundle name "ORIGINAL" is stored as dc.title metadata on the bundle entity,
 * so the queries join metadatavalue on the bundle uuid to filter by name.
 *
 * All three methods issue a single SQL round-trip per call.
 */
@Component
public class CollectionStatsQueryHelper {

    /**
     * SQL fragment shared by all three queries.
     *
     * Selects per-item page count and accessioned date via correlated subqueries:
     *   page_count — dc.format.extent on the item (numeric values only, LIMIT 1)
     *   acc_date   — dc.date.accessioned on the item (first 10 chars, LIMIT 1)
     *
     * No bundle/bitstream joins needed; both values are item-level metadata.
     * Items with no extent value contribute 0 pages.
     * Items with no accessioned date return NULL acc_date; outer WHERE treats
     * NULL as passing the date filter (no filter applied).
     */
    private static final String INNER_SQL =
        "SELECT i.uuid AS item_uuid, i.submitter_id, " +
        "       COALESCE((SELECT CAST(mv.text_value AS INTEGER) " +
        "                   FROM metadatavalue mv " +
        "                   JOIN metadatafieldregistry mf ON mf.metadata_field_id = mv.metadata_field_id " +
        "                   JOIN metadataschemaregistry ms ON ms.metadata_schema_id = mf.metadata_schema_id " +
        "                  WHERE mv.dspace_object_id = i.uuid " +
        "                    AND ms.short_id = 'dc' " +
        "                    AND mf.element  = 'format' " +
        "                    AND mf.qualifier = 'extent' " +
        "                    AND mv.text_value ~ '^[0-9]+$' " +
        "                  LIMIT 1), 0) AS page_count, " +
        "       (SELECT substring(mv.text_value, 1, 10) " +
        "          FROM metadatavalue mv " +
        "          JOIN metadatafieldregistry mf ON mf.metadata_field_id = mv.metadata_field_id " +
        "          JOIN metadataschemaregistry ms ON ms.metadata_schema_id = mf.metadata_schema_id " +
        "         WHERE mv.dspace_object_id = i.uuid " +
        "           AND ms.short_id = 'dc' " +
        "           AND mf.element  = 'date' " +
        "           AND mf.qualifier = 'accessioned' " +
        "         LIMIT 1) AS acc_date " +
        "FROM item i " +
        "WHERE i.owning_collection = CAST(:collectionId AS uuid) " +
        "  AND i.in_archive = true";

    @Autowired
    private HibernateDBConnection dbConnection;

    /**
     * Returns the total sum of dc.format.extent across all archived items in
     * the collection (one SQL query).
     */
    public int getTotalPageCount(Context context, UUID collectionId,
                                 String startDate, String endDate) throws SQLException {
        String sql =
            "SELECT COALESCE(SUM(page_count), 0) FROM (" + INNER_SQL + ") sub " +
            "WHERE (:startDate = '' OR CAST(sub.acc_date AS date) >= CAST(:startDate AS date)) " +
            "  AND (:endDate   = '' OR CAST(sub.acc_date AS date) <= CAST(:endDate   AS date))";

        Session session = dbConnection.getSession();
        Object result = session.createNativeQuery(sql)
                .setParameter("collectionId", collectionId.toString())
                .setParameter("startDate", startDate == null ? "" : startDate)
                .setParameter("endDate", endDate == null ? "" : endDate)
                .getSingleResult();
        return result == null ? 0 : ((Number) result).intValue();
    }

    /**
     * Returns a map of item UUID → page count for all archived items in the
     * collection (one SQL query).
     */
    public Map<UUID, Integer> getPageCountPerItem(Context context, UUID collectionId,
                                                  String startDate, String endDate) throws SQLException {
        String sql =
            "SELECT item_uuid, page_count FROM (" + INNER_SQL + ") sub " +
            "WHERE (:startDate = '' OR CAST(sub.acc_date AS date) >= CAST(:startDate AS date)) " +
            "  AND (:endDate   = '' OR CAST(sub.acc_date AS date) <= CAST(:endDate   AS date))";

        Session session = dbConnection.getSession();
        @SuppressWarnings("unchecked")
        List<Object[]> rows = session.createNativeQuery(sql)
                .setParameter("collectionId", collectionId.toString())
                .setParameter("startDate", startDate == null ? "" : startDate)
                .setParameter("endDate", endDate == null ? "" : endDate)
                .getResultList();

        Map<UUID, Integer> result = new HashMap<>(rows.size() * 2);
        for (Object[] row : rows) {
            UUID itemId = UUID.fromString(row[0].toString());
            int pages = row[1] == null ? 0 : ((Number) row[1]).intValue();
            result.put(itemId, pages);
        }
        return result;
    }

    /**
     * Returns a map of item UUID → page count for an arbitrary set of item UUIDs,
     * with no archive/collection filter (one SQL query).
     *
     * <p>Used for workflow items which are not yet archived and therefore absent
     * from {@link #getPageCountPerItem} (which requires {@code in_archive = true}).
     * Only numeric {@code dc.format.extent} values are counted; non-numeric values
     * contribute 0 pages.
     *
     * @param context the DSpace context
     * @param itemIds the set of item UUIDs to look up; returns an empty map if empty
     * @return map from item UUID to page count (0 for items with no numeric extent)
     * @throws SQLException if the underlying Hibernate query fails
     */
    public Map<UUID, Integer> getPageCountForWorkflowItems(Context context,
                                                           java.util.Collection<UUID> itemIds)
            throws SQLException {
        if (itemIds == null || itemIds.isEmpty()) {
            return new HashMap<>();
        }

        // Build a VALUES list so we can pass the UUIDs as a set without N+1 queries.
        // Each UUID is cast explicitly to avoid type-resolution issues in PostgreSQL.
        StringBuilder values = new StringBuilder();
        java.util.List<String> idStrings = new java.util.ArrayList<>(itemIds.size());
        for (UUID id : itemIds) {
            idStrings.add(id.toString());
        }
        for (int i = 0; i < idStrings.size(); i++) {
            if (i > 0) {
                values.append(", ");
            }
            values.append("(CAST('").append(idStrings.get(i)).append("' AS uuid))");
        }

        String sql =
            "SELECT i.uuid AS item_uuid, " +
            "       COALESCE((SELECT CAST(mv.text_value AS INTEGER) " +
            "                   FROM metadatavalue mv " +
            "                   JOIN metadatafieldregistry mf " +
            "                     ON mf.metadata_field_id = mv.metadata_field_id " +
            "                   JOIN metadataschemaregistry ms " +
            "                     ON ms.metadata_schema_id = mf.metadata_schema_id " +
            "                  WHERE mv.dspace_object_id = i.uuid " +
            "                    AND ms.short_id = 'dc' " +
            "                    AND mf.element   = 'format' " +
            "                    AND mf.qualifier = 'extent' " +
            "                    AND mv.text_value ~ '^[0-9]+$' " +
            "                  LIMIT 1), 0) AS page_count " +
            "FROM item i " +
            "WHERE i.uuid IN (SELECT v FROM (VALUES " + values + ") AS t(v))";

        Session session = dbConnection.getSession();
        @SuppressWarnings("unchecked")
        List<Object[]> rows = session.createNativeQuery(sql).getResultList();

        Map<UUID, Integer> result = new HashMap<>(rows.size() * 2);
        for (Object[] row : rows) {
            UUID itemId = UUID.fromString(row[0].toString());
            int pages = row[1] == null ? 0 : ((Number) row[1]).intValue();
            result.put(itemId, pages);
        }
        return result;
    }

    /**
     * Returns the total sum of dc.format.extent across <em>all</em> archived items
     * in the repository whose submitter matches {@code userId} (one SQL query,
     * no collection filter).
     *
     * <p>Only numeric extent values (matching {@code ^[0-9]+$}) are counted;
     * non-numeric values are skipped by the inner {@code CAST} guard.
     * Withdrawn items are excluded — page counts are for archived content only,
     * mirroring the collection-scoped behaviour.
     *
     * @param context the DSpace context (used for Hibernate session resolution)
     * @param userId  the UUID of the EPerson whose items are to be summed
     * @return total page count (0 if the user has no archived items or none
     *         carry a numeric dc.format.extent value)
     * @throws SQLException if the underlying Hibernate query fails
     */
    public int getTotalPageCountForUser(Context context, UUID userId) throws SQLException {
        // Single native SQL query:
        //   – selects all archived items belonging to this submitter
        //   – pulls dc.format.extent (digits only) via a correlated subquery
        //   – sums the per-item page counts in one round-trip
        String sql =
            "SELECT COALESCE(SUM(" +
            "    COALESCE((SELECT CAST(mv.text_value AS INTEGER) " +
            "                FROM metadatavalue mv " +
            "                JOIN metadatafieldregistry mf " +
            "                  ON mf.metadata_field_id = mv.metadata_field_id " +
            "                JOIN metadataschemaregistry ms " +
            "                  ON ms.metadata_schema_id = mf.metadata_schema_id " +
            "               WHERE mv.dspace_object_id = i.uuid " +
            "                 AND ms.short_id = 'dc' " +
            "                 AND mf.element   = 'format' " +
            "                 AND mf.qualifier = 'extent' " +
            "                 AND mv.text_value ~ '^[0-9]+$' " +
            "               LIMIT 1), 0)" +
            "), 0) " +
            "FROM item i " +
            "WHERE i.submitter_id = CAST(:userId AS uuid) " +
            "  AND i.in_archive = true";

        Session session = dbConnection.getSession();
        Object result = session.createNativeQuery(sql)
                .setParameter("userId", userId.toString())
                .getSingleResult();
        return result == null ? 0 : ((Number) result).intValue();
    }

    /**
     * Returns a map of submitter UUID (as String) → total page count for all
     * archived items in the collection (one SQL query).
     */
    public Map<String, Integer> getPageCountPerSubmitter(Context context, UUID collectionId,
                                                        String startDate, String endDate) throws SQLException {
        String sql =
            "SELECT submitter_id, SUM(page_count) AS total_pages " +
            "FROM (" + INNER_SQL + ") sub " +
            "WHERE submitter_id IS NOT NULL " +
            "  AND (:startDate = '' OR CAST(sub.acc_date AS date) >= CAST(:startDate AS date)) " +
            "  AND (:endDate   = '' OR CAST(sub.acc_date AS date) <= CAST(:endDate   AS date)) " +
            "GROUP BY submitter_id";

        Session session = dbConnection.getSession();
        @SuppressWarnings("unchecked")
        List<Object[]> rows = session.createNativeQuery(sql)
                .setParameter("collectionId", collectionId.toString())
                .setParameter("startDate", startDate == null ? "" : startDate)
                .setParameter("endDate", endDate == null ? "" : endDate)
                .getResultList();

        Map<String, Integer> result = new HashMap<>(rows.size() * 2);
        for (Object[] row : rows) {
            String submitterId = row[0].toString();
            int pages = row[1] == null ? 0 : ((Number) row[1]).intValue();
            result.put(submitterId, pages);
        }
        return result;
    }
}
