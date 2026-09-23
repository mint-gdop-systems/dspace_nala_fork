package org.dspace.app.rest.repository;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.dspace.app.rest.model.CollectionUserContentStatsRest;
import org.dspace.app.rest.model.CollectionUserContentStatsRest.UserRow;
import org.dspace.app.rest.utils.CollectionStatsQueryHelper;
import org.dspace.authorize.service.AuthorizeService;
import org.dspace.content.Collection;
import org.dspace.content.Item;
import org.dspace.content.service.CollectionService;
import org.dspace.content.service.ItemService;
import org.dspace.core.Context;
import org.dspace.eperson.EPerson;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component(CollectionUserContentStatsRest.CATEGORY + "." + CollectionUserContentStatsRest.PLURAL_NAME)
public class CollectionUserContentStatsRestRepository
        extends DSpaceRestRepository<CollectionUserContentStatsRest, UUID> {

    @Autowired
    private ItemService itemService;

    @Autowired
    private CollectionService collectionService;

    @Autowired
    private AuthorizeService authorizeService;

    @Autowired
    private CollectionStatsQueryHelper queryHelper;

    @Override
    @PreAuthorize("isAuthenticated()")
    public CollectionUserContentStatsRest findOne(Context context, UUID collectionId) {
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

            // keyed by submitter UUID to preserve insertion order
            Map<UUID, UserRow> rowMap = new LinkedHashMap<>();
            Map<String, Integer> pageCountBySubmitter =
                    queryHelper.getPageCountPerSubmitter(context, collectionId, null, null);

            Iterator<Item> items = itemService.findByCollection(context, collection);
            while (items.hasNext()) {
                Item item = items.next();
                EPerson submitter = item.getSubmitter();
                if (submitter == null) {
                    continue;
                }

                UUID uid = submitter.getID();
                rowMap.computeIfAbsent(uid, k -> {
                    UserRow r = new UserRow();
                    r.setUserId(uid.toString());
                    r.setFullName(submitter.getFullName());
                    r.setEmail(submitter.getEmail());
                    r.setTotalPageCount(
                            pageCountBySubmitter.getOrDefault(uid.toString(), 0));
                    return r;
                });

                UserRow row = rowMap.get(uid);
                row.setSubmittedCount(row.getSubmittedCount() + 1);
            }

            CollectionUserContentStatsRest result = new CollectionUserContentStatsRest();
            result.setId(collectionId.toString());
            result.setUsers(new ArrayList<>(rowMap.values()));
            return result;

        } catch (SQLException e) {
            throw new RuntimeException(e.getMessage(), e);
        } catch (org.dspace.discovery.SearchServiceException e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    @Override
    public Page<CollectionUserContentStatsRest> findAll(Context context, Pageable pageable) {
        return null;
    }

    @Override
    public Class<CollectionUserContentStatsRest> getDomainClass() {
        return CollectionUserContentStatsRest.class;
    }
}
