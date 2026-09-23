package org.dspace.app.rest.model.hateoas;

import org.dspace.app.rest.model.CollectionContentStatsRest;
import org.dspace.app.rest.model.hateoas.annotations.RelNameDSpaceResource;
import org.dspace.app.rest.utils.Utils;

@RelNameDSpaceResource(CollectionContentStatsRest.NAME)
public class CollectionContentStatsResource extends DSpaceResource<CollectionContentStatsRest> {
    public CollectionContentStatsResource(CollectionContentStatsRest content, Utils utils) {
        super(content, utils);
    }
}
