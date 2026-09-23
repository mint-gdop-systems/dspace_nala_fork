package org.dspace.app.rest.model;

import java.util.List;

import org.dspace.app.rest.RestResourceController;

public class CollectionUserSubmissionsRest extends BaseObjectRest<String> {
    public static final String NAME = "collectionusersubmissions";
    public static final String PLURAL_NAME = "collectionusersubmissions";
    public static final String CATEGORY = RestModel.STATISTICS;

    private String collectionId;
    private String collectionName;
    private int totalItems;
    private List<ItemRow> items;

    public static class ItemRow {
        private String itemId;
        private String handle;
        private String title;
        private String submitterId;
        private String submitterName;
        private String submitterEmail;
        private String status;
        private String submissionDate;
        private int fileCount;
        private int pageCount;

        public String getItemId() { return itemId; }
        public void setItemId(String itemId) { this.itemId = itemId; }

        public String getHandle() { return handle; }
        public void setHandle(String handle) { this.handle = handle; }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getSubmitterId() { return submitterId; }
        public void setSubmitterId(String submitterId) { this.submitterId = submitterId; }

        public String getSubmitterName() { return submitterName; }
        public void setSubmitterName(String submitterName) { this.submitterName = submitterName; }

        public String getSubmitterEmail() { return submitterEmail; }
        public void setSubmitterEmail(String submitterEmail) { this.submitterEmail = submitterEmail; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getSubmissionDate() { return submissionDate; }
        public void setSubmissionDate(String submissionDate) { this.submissionDate = submissionDate; }

        public int getFileCount() { return fileCount; }
        public void setFileCount(int fileCount) { this.fileCount = fileCount; }

        public int getPageCount() { return pageCount; }
        public void setPageCount(int pageCount) { this.pageCount = pageCount; }
    }

    public String getCollectionId() { return collectionId; }
    public void setCollectionId(String collectionId) { this.collectionId = collectionId; }

    public String getCollectionName() { return collectionName; }
    public void setCollectionName(String collectionName) { this.collectionName = collectionName; }

    public int getTotalItems() { return totalItems; }
    public void setTotalItems(int totalItems) { this.totalItems = totalItems; }

    public List<ItemRow> getItems() { return items; }
    public void setItems(List<ItemRow> items) { this.items = items; }

    @Override
    public String getCategory() { return CATEGORY; }

    @Override
    public Class<RestResourceController> getController() { return RestResourceController.class; }

    @Override
    public String getType() { return NAME; }

    @Override
    public String getTypePlural() { return PLURAL_NAME; }
}
