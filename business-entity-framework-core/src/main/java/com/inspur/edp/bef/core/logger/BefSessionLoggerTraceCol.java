package com.inspur.edp.bef.core.logger;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import java.util.List;
import java.util.Map;

@Path("")
@Produces(javax.ws.rs.core.MediaType.APPLICATION_JSON)
public class BefSessionLoggerTraceCol {

    private final BefSessionLog befSessionLog;

    public BefSessionLoggerTraceCol(BefSessionLog befSessionLog) {
        this.befSessionLog = befSessionLog;
    }

    @Path("openloggertrace")
    @GET
    public String openLoggerTrace() {
        return befSessionLog.openLoggerTrace();
    }

    @Path("closeloggertrace")
    @GET
    public String closeLoggerTrace() {
        return befSessionLog.closeLoggerTrace();
    }

    @Path("openstacktrace")
    @GET
    public String openStackTrace() {
        return befSessionLog.openStackTrace();
    }

    @Path("closestacktrace")
    @GET
    public String closeStackTrace() {
        return befSessionLog.closeStackTrace();
    }

    @Path("enablesetRedisinfo")
    @GET
    public String enableSetRedisInfo() {
        return befSessionLog.enableSetRedisInfo();
    }

    @Path("disenablesetredisinfo")
    @GET
    public String disenableSetRedisInfo() {
        return befSessionLog.disEnableSetRedisInfo();
    }

    @Path("getsessiontraceinfo")
    @GET
    @Produces("application/json")
    public List<Map<String, Object>> getSessionTraceInfo(
            @QueryParam(value = "minutes") int minutes,
            @QueryParam(value = "maxCount") int maxCount,
            @QueryParam(value = "filePath") String filePath) {
        if (filePath == null) {
            filePath = "";
        }
        FilterParam filterParam = new FilterParam(minutes, maxCount, filePath);
        return befSessionLog.getSessionTraceInfo(filterParam);
    }

}
