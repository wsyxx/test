package com.inspur.edp.bef.core.logger;

import io.iec.edp.caf.rest.RESTEndpoint;
import org.springframework.context.annotation.Bean;

public class BefSessionLoggerTraceConfig {

    @Bean
    public RESTEndpoint getBefSessionLoggerTraceCol() {
        return new RESTEndpoint(
                "/befruntime/logger/v1.0/befcontextlog",
                new BefSessionLoggerTraceCol(new BefSessionLoggerTrace())
        );
    }

}
