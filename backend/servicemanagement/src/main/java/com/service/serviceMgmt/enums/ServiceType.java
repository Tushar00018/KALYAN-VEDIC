package com.service.serviceMgmt.enums;

import lombok.Getter;

public enum ServiceType {
    MINI_HALL("Mini Hall", ServiceCategory.VENUE),
    MEDIUM_HALL("Medium Hall", ServiceCategory.VENUE),
    LARGE_HALL("Large Hall", ServiceCategory.VENUE),
    CATERING("Catering & ServiceIndex", ServiceCategory.FOOD),
    MUSIC("Music & DJ", ServiceCategory.ENTERTAINMENT),
    PHOTOSHOOT("Photography", ServiceCategory.MEDIA),
    DECORATION("Decoration", ServiceCategory.DECOR);

    @Getter
    private final String displayName;
    @Getter
    private final ServiceCategory category;

    ServiceType(String displayName, ServiceCategory category) {
        this.displayName = displayName;
        this.category = category;
    }
}
