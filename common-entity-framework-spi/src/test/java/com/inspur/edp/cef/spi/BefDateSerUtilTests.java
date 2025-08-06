package com.inspur.edp.cef.spi;

import com.inspur.edp.cef.spi.jsonser.abstractcefchange.BefDateSerUtil;
import org.junit.jupiter.api.Test;

import java.util.Date;

public class BefDateSerUtilTests {
    @Test
    public void dateSerialize() {
        String str = "2020-02-14T15:00:50";
        Date date = BefDateSerUtil.getInstance().readDateTime(str);

        str = "2020-02-01T11:26:57+08:00";
        date = BefDateSerUtil.getInstance().readDateTime(str);

        str = "2020-02-01T11:26:57Z";
        date = BefDateSerUtil.getInstance().readDateTime(str);
    }
}
