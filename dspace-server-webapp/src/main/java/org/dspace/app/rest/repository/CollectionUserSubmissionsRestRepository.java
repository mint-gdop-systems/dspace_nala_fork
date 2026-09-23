package org.dspace.app.rest.repository;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;

import org.dspace.app.rest.model.CollectionUserSubmissionsRest;
import org.dspace.app.rest.model.CollectionUserSubmissionsRest.ItemRow;
import org.dspace.app.rest.utils.CollectionStatsQueryHelper;
import org.dspace.authorize.service.AuthorizeService;
import org.dspace.content.Bundle;
import org.dspace.content.Collection;
import org.dspace.content.Item;
import org.dspace.content.WorkspaceItem;
import org.dspace.content.service.CollectionService;
import org.dspace.content.service.ItemService;
import org.dspace.content.service.WorkspaceItemService;
import org.dspace.core.Context;
import org.dspace.eperson.EPerson;
import org.dspace.eperson.service.EPersonService;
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

@Component(CollectionUserSubmissionsRest.CATEGORY + "." + CollectionUserSubmissionsRest.PLURAL_NAME)
public class CollectionUserSubmissionsRestRepository
        extends DSpaceRestRepository<CollectionUserSubmissionsRest, UUID> {

    @Autowired
    private ItemService itemService;

    @Autowired
    private WorkspaceItemService workspaceItemService;

    @Autowired
    private XmlWorkflowItemService xmlWorkflowItemService;

    @Autowired
    private ClaimedTaskService claimedTaskService;

    @Autowired
    private PoolTaskService poolTaskService;

    @Autowired
    private CollectionService collectionService;

    @Autowired
    private AuthorizeService authorizeService;

    @Autowired
    private EPersonService ePersonService;

    @Autowired
    private CollectionStatsQueryHelper queryHelper;

    @Override
    @PreAuthorize("isAuthenticated()")
    public CollectionUserSubmissionsRest findOne(Context context, UUID collectionId) {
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

            // Read query params
            String startDate = null;
            String endDate = null;
            UUID filterUserId = null;
            ServletRequestAttributes requestAttributes =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (requestAttributes != null) {
                HttpServletRequest request = requestAttributes.getRequest();
                String sd = request.getParameter("startDate");
                String ed = request.getParameter("endDate");
                String uid = request.getParameter("userId");
                if (sd != null && !sd.isBlank()) {
                    startDate = sd.trim();
                }
                if (ed != null && !ed.isBlank()) {
                    endDate = ed.trim();
                }
                if (uid != null && !uid.isBlank()) {
                    filterUserId = UUID.fromString(uid.trim());
                }
            }

            List<ItemRow> rows = new ArrayList<>();
            Map<UUID, Integer> pageCountMap = queryHelper.getPageCountPerItem(context, collectionId, startDate, endDate);

            // --- Archived items ---
            Iterator<Item> archivedItems = itemService.findByCollection(context, collection);
            while (archivedItems.hasNext()) {
                Item item = archivedItems.next();
                EPerson submitter = item.getSubmitter();
                if (filterUserId != null && (submitter == null
                        || !submitter.getID().equals(filterUserId))) {
                    continue;
                }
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
                String status = item.isWithdrawn() ? "Withdrawn" : "Archived";
                rows.add(buildRow(context, item, submitter, status, accessioned, pageCountMap));
            }

            // --- Workflow items ---
            List<XmlWorkflowItem> wfItems = xmlWorkflowItemService
                    .findAllInCollection(context, 0, Integer.MAX_VALUE, collection);
            for (XmlWorkflowItem wfItem : wfItems) {
                Item item = wfItem.getItem();
                EPerson submitter = item.getSubmitter();
                if (filterUserId != null && (submitter == null
                        || !submitter.getID().equals(filterUserId))) {
                    continue;
                }
                String stepId = resolveWorkflowStep(context, wfItem);
                String submitted = itemService.getMetadataFirstValue(
                        item, "dc", "date", "submitted", Item.ANY);
                rows.add(buildRow(context, item, submitter, stepId, submitted, pageCountMap));
            }

            // --- Workspace items ---
            List<WorkspaceItem> wsItems = workspaceItemService.findByCollection(context, collection);
            for (WorkspaceItem wsItem : wsItems) {
                Item item = wsItem.getItem();
                EPerson submitter = item.getSubmitter();
                if (filterUserId != null && (submitter == null
                        || !submitter.getID().equals(filterUserId))) {
                    continue;
                }
                String submitted = itemService.getMetadataFirstValue(
                        item, "dc", "date", "submitted", Item.ANY);
                rows.add(buildRow(context, item, submitter, "Workspace", submitted, pageCountMap));
            }

            CollectionUserSubmissionsRest result = new CollectionUserSubmissionsRest();
            result.setId(collectionId.toString());
            result.setCollectionId(collectionId.toString());
            result.setCollectionName(collectionService.getMetadataFirstValue(
                    collection, "dc", "title", null, Item.ANY));
            result.setTotalItems(rows.size());
            result.setItems(rows);
            return result;

        } catch (SQLException e) {
            throw new RuntimeException(e.getMessage(), e);
        } catch (org.dspace.discovery.SearchServiceException e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    private String resolveWorkflowStep(Context context, XmlWorkflowItem wfItem) throws SQLException {
        List<ClaimedTask> claimed = claimedTaskService.findByWorkflowItem(context, wfItem);
        if (claimed != null && !claimed.isEmpty()) {
            String stepId = claimed.get(0).getStepID();
            if (stepId != null) {
                return stepId;
            }
        }
        List<PoolTask> poolTasks = poolTaskService.find(context, wfItem);
        if (poolTasks != null && !poolTasks.isEmpty()) {
            String stepId = poolTasks.get(0).getStepID();
            if (stepId != null) {
                return stepId;
            }
        }
        return "workflow";
    }

    private ItemRow buildRow(Context context, Item item, EPerson submitter,
                             String status, String submissionDate,
                             Map<UUID, Integer> pageCountMap) throws SQLException {
        ItemRow row = new ItemRow();
        row.setItemId(item.getID().toString());
        row.setHandle(item.getHandle());
        row.setTitle(itemService.getMetadataFirstValue(item, "dc", "title", null, Item.ANY));
        row.setStatus(status);
        row.setSubmissionDate(submissionDate);

        if (submitter != null) {
            row.setSubmitterId(submitter.getID().toString());
            row.setSubmitterName(submitter.getFullName());
            row.setSubmitterEmail(submitter.getEmail());
        }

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
    public Page<CollectionUserSubmissionsRest> findAll(Context context, Pageable pageable) {
        return null;
    }

    @Override
    public Class<CollectionUserSubmissionsRest> getDomainClass() {
        return CollectionUserSubmissionsRest.class;
    }
}
