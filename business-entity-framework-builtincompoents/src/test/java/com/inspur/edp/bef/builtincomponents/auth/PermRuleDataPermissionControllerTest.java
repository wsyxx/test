package com.inspur.edp.bef.builtincomponents.auth;

import com.inspur.edp.bef.api.be.IBEContext;
import io.iec.edp.caf.securityentry.api.data.SecurityEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.mockito.Mockito.mock;

/**
 * @author: wangmj
 * @date: 2024/11/13
 * @Description:
 **/

@ExtendWith(MockitoExtension.class)
class PermRuleDataPermissionControllerTest {

    @InjectMocks
    private PermRuleDataPermissionController permRuleDataPermissionController;
    @Test
    void checkDataAuthority() {
    }


    @Test
    void getQueryAuthInfo() {
    }
}