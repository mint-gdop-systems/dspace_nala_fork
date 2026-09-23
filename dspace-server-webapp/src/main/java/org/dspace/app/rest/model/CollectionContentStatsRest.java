package org.dspace.app.rest.model;

import org.dspace.app.rest.RestResourceController;

public class CollectionContentStatsRest extends BaseObjectRest<String> {
    public static final String NAME = "collectioncontentstats";
    public static final String PLURAL_NAME = "collectioncontentstats";
    public static final String CATEGORY = RestModel.STATISTICS;

    private String collectionId;
    private String collectionName;
    private int totalItems;
    private int archivedCount;
    private int workflowCount;
    private int totalPageCount;

    public String getCollectionId() { return collectionId; }
    public void setCollectionId(String collectionId) { this.collectionId = collectionId; }

    public String getCollectionName() { return collectionName; }
    public void setCollectionName(String collectionName) { this.collectionName = collectionName; }

    public int getTotalItems() { return totalItems; }
    public void setTotalItems(int totalItems) { this.totalItems = totalItems; }

    public int getArchivedCount() { return archivedCount; }
    public void setArchivedCount(int archivedCount) { this.archivedCount = archivedCount; }

    public int getWorkflowCount() { return workflowCount; }
    public void setWorkflowCount(int workflowCount) { this.workflowCount = workflowCount; }

    public int getTotalPageCount() { return totalPageCount; }
    public void setTotalPageCount(int totalPageCount) { this.totalPageCount = totalPageCount; }

    @Override
    public String getCategory() { return CATEGORY; }

    @Override
    public Class<RestResourceController> getController() { return RestResourceController.class; }

    @Override
    public String getType() { return NAME; }

    @Override
    public String getTypePlural() { return PLURAL_NAME; }
}
