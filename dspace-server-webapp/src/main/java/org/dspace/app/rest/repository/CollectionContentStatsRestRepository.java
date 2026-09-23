package org.dspace.app.rest.repository;

import java.sql.SQLException;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;

import org.dspace.app.rest.model.CollectionContentStatsRest;
import org.dspace.app.rest.utils.CollectionStatsQueryHelper;
import org.dspace.authorize.service.AuthorizeService;
import org.dspace.content.Collection;
import org.dspace.content.Item;
import org.dspace.content.service.CollectionService;
import org.dspace.content.service.ItemService;
import org.dspace.core.Context;
import org.dspace.xmlworkflow.storedcomponents.XmlWorkflowItem;
import org.dspace.xmlworkflow.storedcomponents.service.XmlWorkflowItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Component(CollectionContentStatsRest.CATEGORY + "." + CollectionContentStatsRest.PLURAL_NAME)
public class CollectionContentStatsRestRepository extends DSpaceRestRepository<CollectionContentStatsRest, UUID> {

    @Autowired
    private ItemService itemService;

    @Autowired
    private XmlWorkflowItemService xmlWorkflowItemService;

    @Autowired
    private CollectionService collectionService;

    @Autowired
    private AuthorizeService authorizeService;

    @Autowired
    private CollectionStatsQueryHelper queryHelper;

    @Override
    @PreAuthorize("isAuthenticated()")
    public CollectionContentStatsRest findOne(Context context, UUID collectionId) {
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
                    throw new AccessDeniedException("You are not authorized to view statistics for this collection");
                }
            }

            CollectionContentStatsRest stats = new CollectionContentStatsRest();
            stats.setId(collectionId.toString());
            stats.setCollectionId(collectionId.toString());
            stats.setCollectionName(collectionService.getMetadataFirstValue(collection, "dc", "title", null, Item.ANY));

            String startDate = null;
            String endDate = null;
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

            int archivedCount = 0;

            Iterator<Item> archivedItems = itemService.findByCollection(context, collection);
            while (archivedItems.hasNext()) {
                Item item = archivedItems.next();
                if (startDate != null || endDate != null) {
                    String accessioned = itemService.getMetadataFirstValue(
                            item, "dc", "date", "accessioned", Item.ANY);
                    if (accessioned == null || accessioned.length() < 10) {
                        continue;
                    }
                    String itemDate = accessioned.substring(0, 10);
                    if (startDate != null && itemDate.compareTo(startDate) < 0) {
                        continue;
                    }
                    if (endDate != null && itemDate.compareTo(endDate) > 0) {
                        continue;
                    }
                }
                archivedCount++;
            }

            int totalPageCount = queryHelper.getTotalPageCount(context, collectionId, startDate, endDate);

            List<XmlWorkflowItem> wfItems = xmlWorkflowItemService
                    .findAllInCollection(context, 0, Integer.MAX_VALUE, collection);
            int workflowCount = wfItems.size();

            stats.setArchivedCount(archivedCount);
            stats.setWorkflowCount(workflowCount);
            stats.setTotalItems(archivedCount + workflowCount);
            stats.setTotalPageCount(totalPageCount);

            return stats;
        } catch (SQLException e) {
            throw new RuntimeException(e.getMessage(), e);
        } catch (org.dspace.discovery.SearchServiceException e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    @Override
    public Page<CollectionContentStatsRest> findAll(Context context, Pageable pageable) {
        return null;
    }

    @Override
    public Class<CollectionContentStatsRest> getDomainClass() {
        return CollectionContentStatsRest.class;
    }
}
