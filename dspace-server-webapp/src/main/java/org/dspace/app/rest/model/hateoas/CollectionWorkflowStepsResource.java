package org.dspace.app.rest.model.hateoas;

import org.dspace.app.rest.model.CollectionWorkflowStepsRest;
import org.dspace.app.rest.model.hateoas.annotations.RelNameDSpaceResource;
import org.dspace.app.rest.utils.Utils;

@RelNameDSpaceResource(CollectionWorkflowStepsRest.NAME)
public class CollectionWorkflowStepsResource extends DSpaceResource<CollectionWorkflowStepsRest> {
    public CollectionWorkflowStepsResource(CollectionWorkflowStepsRest content, Utils utils) {
        super(content, utils);
    }
}
