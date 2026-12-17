package com.aidtaas.mobius.event.service.constants;

import java.util.List;

public class CommonConstants {


    private CommonConstants() {
    }

    public static final String SERVICE_NAME = "mobius-event-stream";

    public final static List<String> DEFAULT_SKIP_PATHS = List.of(
            "actuator", "health", "metrics", "error",
            "prometheus", "swagger", "api-docs", "favicon", "webjars");

    public static final String HEADER_AUTHORIZATION = "Authorization";

    public static final String TF_DB_NAME = "targettingFramework";

}
