package org.dspace.app.rest.model;

import java.util.ArrayList;
import java.util.List;

import org.dspace.app.rest.RestResourceController;

public class CollectionUserContentStatsRest extends BaseObjectRest<String> {
    public static final String NAME = "collectionusercontentstats";
    public static final String PLURAL_NAME = "collectionusercontentstats";
    public static final String CATEGORY = RestModel.STATISTICS;

    private List<UserRow> users = new ArrayList<>();

    public List<UserRow> getUsers() { return users; }
    public void setUsers(List<UserRow> users) { this.users = users; }

    public static class UserRow {
        private String userId;
        private String fullName;
        private String email;
        private int submittedCount;
        private int totalPageCount;

        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public int getSubmittedCount() { return submittedCount; }
        public void setSubmittedCount(int submittedCount) { this.submittedCount = submittedCount; }

        public int getTotalPageCount() { return totalPageCount; }
        public void setTotalPageCount(int totalPageCount) { this.totalPageCount = totalPageCount; }
    }

    @Override
    public String getCategory() { return CATEGORY; }

    @Override
    public Class<RestResourceController> getController() { return RestResourceController.class; }

    @Override
    public String getType() { return NAME; }

    @Override
    public String getTypePlural() { return PLURAL_NAME; }
}
