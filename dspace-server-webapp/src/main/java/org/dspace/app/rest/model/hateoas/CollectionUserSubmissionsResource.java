package org.dspace.app.rest.model.hateoas;

import org.dspace.app.rest.model.CollectionUserSubmissionsRest;
import org.dspace.app.rest.model.hateoas.annotations.RelNameDSpaceResource;
import org.dspace.app.rest.utils.Utils;

@RelNameDSpaceResource(CollectionUserSubmissionsRest.NAME)
public class CollectionUserSubmissionsResource extends DSpaceResource<CollectionUserSubmissionsRest> {
    public CollectionUserSubmissionsResource(CollectionUserSubmissionsRest content, Utils utils) {
        super(content, utils);
    }
}
