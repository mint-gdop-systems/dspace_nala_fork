package org.dspace.app.rest.model;

import org.dspace.app.rest.RestResourceController;

/**
 * REST model for user content statistics.
 */
public class UserContentStatsRest extends BaseObjectRest<String> {
    public static final String NAME = "usercontentstats";
    public static final String PLURAL_NAME = "usercontentstats";
    public static final String CATEGORY = RestModel.STATISTICS;

    // ── per-spec summary fields ──────────────────────────────────────────────
    /** EPerson UUID as a string (mirrors the path variable). */
    private String userId;
    /** EPerson full name. */
    private String fullName;
    /** EPerson e-mail address. */
    private String email;
    /** archivedCount + workflowCount */
    private int totalItems;
    /** Items that are archived or withdrawn and whose submitter is this user. */
    private int archivedCount;
    /** Items currently in the XML workflow submitted by this user. */
    private int workflowCount;
    /** Sum of dc.format.extent (digits only) across this user's archived items. */
    private int totalPageCount;

    // ── legacy nested stats (unchanged) ─────────────────────────────────────
    private MySubmissionStats mySubmission;
    private java.util.Map<String, java.util.Map<String, Integer>> myActions;

    public UserContentStatsRest() {
        this.mySubmission = new MySubmissionStats();
        this.myActions = new java.util.HashMap<>();
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public int getTotalItems() { return totalItems; }
    public void setTotalItems(int totalItems) { this.totalItems = totalItems; }

    public int getArchivedCount() { return archivedCount; }
    public void setArchivedCount(int archivedCount) { this.archivedCount = archivedCount; }

    public int getWorkflowCount() { return workflowCount; }
    public void setWorkflowCount(int workflowCount) { this.workflowCount = workflowCount; }

    public int getTotalPageCount() { return totalPageCount; }
    public void setTotalPageCount(int totalPageCount) { this.totalPageCount = totalPageCount; }

    public MySubmissionStats getMySubmission() {
        return mySubmission;
    }

    public void setMySubmission(MySubmissionStats mySubmission) {
        this.mySubmission = mySubmission;
    }

    public java.util.Map<String, java.util.Map<String, Integer>> getMyActions() {
        return myActions;
    }

    public void setMyActions(java.util.Map<String, java.util.Map<String, Integer>> myActions) {
        this.myActions = myActions;
    }

    public static class MySubmissionStats {
        private WorkspaceStats workspace;
        private WorkflowStats workflow;
        private int archived;
        private int withdrawn;

        public MySubmissionStats() {
            this.workspace = new WorkspaceStats();
            this.workflow = new WorkflowStats();
        }

        public WorkspaceStats getWorkspace() {
            return workspace;
        }

        public void setWorkspace(WorkspaceStats workspace) {
            this.workspace = workspace;
        }

        public WorkflowStats getWorkflow() {
            return workflow;
        }

        public void setWorkflow(WorkflowStats workflow) {
            this.workflow = workflow;
        }

        public int getArchived() {
            return archived;
        }

        public void setArchived(int archived) {
            this.archived = archived;
        }

        public int getWithdrawn() {
            return withdrawn;
        }

        public void setWithdrawn(int withdrawn) {
            this.withdrawn = withdrawn;
        }
    }

    public static class WorkspaceStats {
        private int total;
        private int rejected;

        public int getTotal() {
            return total;
        }

        public void setTotal(int total) {
            this.total = total;
        }

        public int getRejected() {
            return rejected;
        }

        public void setRejected(int rejected) {
            this.rejected = rejected;
        }
    }

    public static class WorkflowStats {
        private java.util.Map<String, Integer> counts = new java.util.HashMap<>();

        public int getTotal() {
            return counts.getOrDefault("total", 0);
        }

        public void setTotal(int total) {
            counts.put("total", total);
        }
        
        @com.fasterxml.jackson.annotation.JsonAnyGetter
        public java.util.Map<String, Integer> getCounts() {
            return counts;
        }

        public void addCount(String stage, int count) {
            counts.put(stage, count);
        }
    }

    @Override
    public String getCategory() {
        return CATEGORY;
    }

    @Override
    public Class<RestResourceController> getController() {
        return RestResourceController.class;
    }

    @Override
    public String getType() {
        return NAME;
    }

    @Override
    public String getTypePlural() {
        return PLURAL_NAME;
    }
}
