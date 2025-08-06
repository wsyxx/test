package com.inspur.edp.cef.api.utils;

import io.iec.edp.caf.commons.utils.StringUtils;
import lombok.SneakyThrows;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.io.WKBReader;
import org.locationtech.jts.io.WKBWriter;
import org.locationtech.jts.io.WKTReader;
import org.locationtech.jts.io.WKTWriter;

/**
 * 空间几何工具类
 */
public class GeometryUtil {

    /**
     * wkt转几何类型
     * @param wkt
     * @return Geometry
     */
    @SneakyThrows
    public static Geometry wkt2Geometry(String wkt) {
        if(StringUtils.isEmpty(wkt))
            return null;
        WKTReader reader = new WKTReader();
        return reader.read(wkt);
    }

    /**
     * 几何类型转wkt
     * @param geometry
     * @return wkt
     */
    public static String geometry2Wkt(Geometry geometry) {
        if(geometry==null)
            return null;
        WKTWriter writer = new WKTWriter();
        return writer.write(geometry);
    }

    @SneakyThrows
    public static Geometry wkb2Geometry(String wkb) {
        if(StringUtils.isEmpty(wkb))
            return null;
        WKBReader reader = new WKBReader();
        return reader.read(WKBReader.hexToBytes(wkb));
    }

    @SneakyThrows
    public static Geometry wkb2Geometry(byte[] wkbBytes) {
        if(wkbBytes==null || wkbBytes.length==0)
            return null;
        WKBReader reader = new WKBReader();
        return reader.read(wkbBytes);
    }


    public static byte[] geometry2Wkb(Geometry geometry) {
        if(geometry==null)
            return null;
        WKBWriter writer = new WKBWriter();
        return writer.write(geometry);
    }

    public static String geometry2WkbString(Geometry geometry) {
        if(geometry==null)
            return null;
        WKBWriter writer = new WKBWriter();
        return WKBWriter.toHex(writer.write(geometry));
    }
}
