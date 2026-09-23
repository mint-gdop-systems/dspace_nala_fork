package org.dspace.app.rest.repository;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;

import org.dspace.app.rest.model.CollectionWorkflowStepsRest;
import org.dspace.app.rest.model.CollectionWorkflowStepsRest.StepStats;
import org.dspace.app.rest.utils.CollectionStatsQueryHelper;
import org.dspace.authorize.service.AuthorizeService;
import org.dspace.content.Collection;
import org.dspace.content.Item;
import org.dspace.content.service.CollectionService;
import org.dspace.content.service.ItemService;
import org.dspace.core.Context;
import org.dspace.xmlworkflow.storedcomponents.ClaimedTask;
import org.dspace.xmlworkflow.storedcomponents.PoolTask;
import org.dspace.xmlworkflow.storedcomponents.XmlWorkflowItem;
import org.dspace.xmlworkflow.storedcomponents.service.ClaimedTaskService;
import org.dspace.xmlworkflow.storedcomponents.service.PoolTaskService;
import org.dspace.xmlworkflow.storedcomponents.service.XmlWorkflowItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Component(CollectionWorkflowStepsRest.CATEGORY + "." + CollectionWorkflowStepsRest.PLURAL_NAME)
public class CollectionWorkflowStepsRestRepository
        extends DSpaceRestRepository<CollectionWorkflowStepsRest, UUID> {

    // The two named workflow steps we track explicitly.
    private static final String STEP_EDIT       = "editstep";
    private static final String STEP_FINAL_EDIT = "finaleditstep";

    @Autowired
    private CollectionService collectionService;

    @Autowired
    private AuthorizeService authorizeService;

    @Autowired
    private XmlWorkflowItemService xmlWorkflowItemService;

    @Autowired
    private ClaimedTaskService claimedTaskService;

    @Autowired
    private PoolTaskService poolTaskService;

    @Autowired
    private ItemService itemService;

    @Autowired
    private CollectionStatsQueryHelper queryHelper;

    @Override
    @PreAuthorize("isAuthenticated()")
    public CollectionWorkflowStepsRest findOne(Context context, UUID collectionId) {
        try {
            Collection collection = collectionService.find(context, collectionId);
            if (collection == null) {
                return null;
            }

            if (!authorizeService.isAdmin(context)) {
                List<Collection> adminCollections = authorizeService
                        .findAdminAuthorizedCollection(context, null, 0, Integer.MAX_VALUE);
                boolean isCollectionAdmin = adminCollections.stream()
                        .anyMatch(c -> c.getID().equals(collectionId));
                if (!isCollectionAdmin) {
                    throw new AccessDeniedException(
                            "You are not authorized to view statistics for this collection");
                }
            }

            // ── Read optional date filter params ─────────────────────────────
            String startDate = null;
            String endDate   = null;
            ServletRequestAttributes requestAttributes =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (requestAttributes != null) {
                HttpServletRequest request = requestAttributes.getRequest();
                String sd = request.getParameter("startDate");
                String ed = request.getParameter("endDate");
                if (sd != null && !sd.isBlank()) {
                    startDate = sd.trim();
                }
                if (ed != null && !ed.isBlank()) {
                    endDate = ed.trim();
                }
            }

            // ── Fetch all workflow items in the collection ────────────────────
            List<XmlWorkflowItem> wfItems = xmlWorkflowItemService
                    .findAllInCollection(context, 0, Integer.MAX_VALUE, collection);

            // Collect UUIDs of all workflow items so we can bulk-fetch page counts
            // in a single SQL query (workflow items are not archived, so we use
            // getPageCountForWorkflowItems rather than getPageCountPerItem).
            List<UUID> allItemIds = new ArrayList<>(wfItems.size());
            for (XmlWorkflowItem wfi : wfItems) {
                allItemIds.add(wfi.getItem().getID());
            }
            Map<UUID, Integer> pageCountMap =
                    queryHelper.getPageCountForWorkflowItems(context, allItemIds);

            // ── Always seed both known steps so response keys are stable ──────
            Map<String, StepStats> steps = new LinkedHashMap<>();
            steps.put(STEP_EDIT,       new StepStats());
            steps.put(STEP_FINAL_EDIT, new StepStats());

            int totalItemsAfterFilter = 0;
            int totalPagesAfterFilter  = 0;

            for (XmlWorkflowItem wfi : wfItems) {
                Item item = wfi.getItem();

                // ── Date filter on dc.date.submitted ─────────────────────────
                if (startDate != null || endDate != null) {
                    String submitted = itemService.getMetadataFirstValue(
                            item, "dc", "date", "submitted", Item.ANY);
                    if (submitted != null && submitted.length() >= 10) {
                        String itemDate = submitted.substring(0, 10);
                        if (startDate != null && itemDate.compareTo(startDate) < 0) {
                            continue;
                        }
                        if (endDate != null && itemDate.compareTo(endDate) > 0) {
                            continue;
                        }
                    }
                    // Items with no dc.date.submitted pass through the date filter
                    // (date unknown — cannot exclude them).
                }

                String stepId  = resolveStepId(context, wfi);
                int    pages   = pageCountMap.getOrDefault(item.getID(), 0);

                // Accumulate into the matching step bucket (ignore unknown steps).
                StepStats bucket = steps.get(stepId);
                if (bucket != null) {
                    bucket.addItem(pages);
                }

                totalItemsAfterFilter++;
                totalPagesAfterFilter += pages;
            }

            CollectionWorkflowStepsRest stats = new CollectionWorkflowStepsRest();
            stats.setId(collectionId.toString());
            stats.setCollectionId(collectionId.toString());
            stats.setCollectionName(
                    collectionService.getMetadataFirstValue(collection, "dc", "title", null, Item.ANY));
            stats.setTotalWorkflowItems(totalItemsAfterFilter);
            stats.setTotalPageCount(totalPagesAfterFilter);
            stats.setSteps(steps);

            return stats;

        } catch (SQLException e) {
            throw new RuntimeException(e.getMessage(), e);
        } catch (org.dspace.discovery.SearchServiceException e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    /**
     * Resolves the current workflow step ID for a workflow item.
     * Prefers a claimed task (step the item is actively being reviewed in);
     * falls back to a pool task (step the item is waiting to be claimed in).
     * Returns {@code "workflow"} if neither is found.
     */
    private String resolveStepId(Context context, XmlWorkflowItem wfi) throws SQLException {
        List<ClaimedTask> claimed = claimedTaskService.findByWorkflowItem(context, wfi);
        if (claimed != null && !claimed.isEmpty()) {
            String stepId = claimed.get(0).getStepID();
            if (stepId != null) {
                return stepId;
            }
        }
        List<PoolTask> pool = poolTaskService.find(context, wfi);
        if (pool != null && !pool.isEmpty()) {
            String stepId = pool.get(0).getStepID();
            if (stepId != null) {
                return stepId;
            }
        }
        return "workflow";
    }

    @Override
    public Page<CollectionWorkflowStepsRest> findAll(Context context, Pageable pageable) {
        return null;
    }

    @Override
    public Class<CollectionWorkflowStepsRest> getDomainClass() {
        return CollectionWorkflowStepsRest.class;
    }
}
