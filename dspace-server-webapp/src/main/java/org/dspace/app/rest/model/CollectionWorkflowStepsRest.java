package org.dspace.app.rest.model;

import java.util.Map;

import org.dspace.app.rest.RestResourceController;

public class CollectionWorkflowStepsRest extends BaseObjectRest<String> {
    public static final String NAME = "collectionworkflowsteps";
    public static final String PLURAL_NAME = "collectionworkflowsteps";
    public static final String CATEGORY = RestModel.STATISTICS;

    private String collectionId;
    private String collectionName;
    private int totalWorkflowItems;
    private int totalPageCount;
    private Map<String, StepStats> steps;

    /**
     * Per-step summary: item count and total page count for that step.
     */
    public static class StepStats {
        private int itemCount;
        private int totalPageCount;

        public StepStats() {}

        public StepStats(int itemCount, int totalPageCount) {
            this.itemCount = itemCount;
            this.totalPageCount = totalPageCount;
        }

        public int getItemCount() { return itemCount; }
        public void setItemCount(int itemCount) { this.itemCount = itemCount; }

        public int getTotalPageCount() { return totalPageCount; }
        public void setTotalPageCount(int totalPageCount) { this.totalPageCount = totalPageCount; }

        public void addItem(int pages) {
            this.itemCount++;
            this.totalPageCount += pages;
        }
    }

    public String getCollectionId() { return collectionId; }
    public void setCollectionId(String collectionId) { this.collectionId = collectionId; }

    public String getCollectionName() { return collectionName; }
    public void setCollectionName(String collectionName) { this.collectionName = collectionName; }

    public int getTotalWorkflowItems() { return totalWorkflowItems; }
    public void setTotalWorkflowItems(int totalWorkflowItems) { this.totalWorkflowItems = totalWorkflowItems; }

    public int getTotalPageCount() { return totalPageCount; }
    public void setTotalPageCount(int totalPageCount) { this.totalPageCount = totalPageCount; }

    public Map<String, StepStats> getSteps() { return steps; }
    public void setSteps(Map<String, StepStats> steps) { this.steps = steps; }

    @Override
    public String getCategory() { return CATEGORY; }

    @Override
    public Class<RestResourceController> getController() { return RestResourceController.class; }

    @Override
    public String getType() { return NAME; }

    @Override
    public String getTypePlural() { return PLURAL_NAME; }
}
