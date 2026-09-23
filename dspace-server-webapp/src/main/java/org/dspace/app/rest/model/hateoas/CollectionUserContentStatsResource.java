package org.dspace.app.rest.model.hateoas;

import org.dspace.app.rest.model.CollectionUserContentStatsRest;
import org.dspace.app.rest.model.hateoas.annotations.RelNameDSpaceResource;
import org.dspace.app.rest.utils.Utils;

@RelNameDSpaceResource(CollectionUserContentStatsRest.NAME)
public class CollectionUserContentStatsResource extends DSpaceResource<CollectionUserContentStatsRest> {
    public CollectionUserContentStatsResource(CollectionUserContentStatsRest content, Utils utils) {
        super(content, utils);
    }
}
