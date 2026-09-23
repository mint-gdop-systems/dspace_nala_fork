package org.dspace.app.rest.repository;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;

import org.dspace.app.rest.model.CollectionItemListRest;
import org.dspace.app.rest.model.CollectionItemListRest.ItemRow;
import org.dspace.app.rest.utils.CollectionStatsQueryHelper;
import org.dspace.authorize.service.AuthorizeService;
import org.dspace.content.Bundle;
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

@Component(CollectionItemListRest.CATEGORY + "." + CollectionItemListRest.PLURAL_NAME)
public class CollectionItemListRestRepository extends DSpaceRestRepository<CollectionItemListRest, UUID> {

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
    public CollectionItemListRest findOne(Context context, UUID collectionId) {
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

            List<ItemRow> rows = new ArrayList<>();
            Map<UUID, Integer> pageCountMap = queryHelper.getPageCountPerItem(context, collectionId, startDate, endDate);

            Iterator<Item> archivedItems = itemService.findByCollection(context, collection);
            while (archivedItems.hasNext()) {
                Item item = archivedItems.next();
                String accessioned = itemService.getMetadataFirstValue(
                        item, "dc", "date", "accessioned", Item.ANY);
                if (startDate != null || endDate != null) {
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
                rows.add(buildRow(item, "Approved", accessioned, pageCountMap));
            }

            List<XmlWorkflowItem> wfItems = xmlWorkflowItemService
                    .findAllInCollection(context, 0, Integer.MAX_VALUE, collection);
            for (XmlWorkflowItem wfItem : wfItems) {
                Item item = wfItem.getItem();
                String submitted = itemService.getMetadataFirstValue(
                        item, "dc", "date", "submitted", Item.ANY);
                rows.add(buildRow(item, "Pending", submitted, pageCountMap));
            }

            CollectionItemListRest result = new CollectionItemListRest();
            result.setId(collectionId.toString());
            result.setCollectionId(collectionId.toString());
            result.setCollectionName(collectionService.getMetadataFirstValue(
                    collection, "dc", "title", null, Item.ANY));
            result.setItems(rows);
            return result;

        } catch (SQLException e) {
            throw new RuntimeException(e.getMessage(), e);
        } catch (org.dspace.discovery.SearchServiceException e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    private ItemRow buildRow(Item item, String status, String submissionDate,
                             Map<UUID, Integer> pageCountMap) throws SQLException {
        ItemRow row = new ItemRow();
        row.setItemId(item.getID().toString());
        row.setHandle(item.getHandle());
        row.setTitle(itemService.getMetadataFirstValue(item, "dc", "title", null, Item.ANY));
        row.setStatus(status);
        row.setSubmissionDate(submissionDate);

        int fileCount = 0;
        for (Bundle bundle : item.getBundles()) {
            if (!"ORIGINAL".equals(bundle.getName())) {
                continue;
            }
            fileCount += bundle.getBitstreams().size();
        }
        row.setFileCount(fileCount);
        row.setPageCount(pageCountMap.getOrDefault(item.getID(), 0));
        return row;
    }

    @Override
    public Page<CollectionItemListRest> findAll(Context context, Pageable pageable) {
        return null;
    }

    @Override
    public Class<CollectionItemListRest> getDomainClass() {
        return CollectionItemListRest.class;
    }
}
