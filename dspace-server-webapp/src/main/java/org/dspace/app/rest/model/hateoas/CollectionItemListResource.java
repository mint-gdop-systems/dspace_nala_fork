package org.dspace.app.rest.model.hateoas;

import org.dspace.app.rest.model.CollectionItemListRest;
import org.dspace.app.rest.model.hateoas.annotations.RelNameDSpaceResource;
import org.dspace.app.rest.utils.Utils;

@RelNameDSpaceResource(CollectionItemListRest.NAME)
public class CollectionItemListResource extends DSpaceResource<CollectionItemListRest> {
    public CollectionItemListResource(CollectionItemListRest content, Utils utils) {
        super(content, utils);
    }
}
