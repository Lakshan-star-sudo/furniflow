package com.furniflow;
import com.furniflow.config.SecurityConfig;
import com.furniflow.controller.*;
import com.furniflow.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({QualityCheckController.class,QualityReworkController.class,FinalInspectionHandoffController.class})
@Import(SecurityConfig.class)
class QualityControlAuthorizationTests {
    @Autowired MockMvc mvc;
    @MockitoBean QualityCheckService checks;
    @MockitoBean QualityReworkService reworks;
    @MockitoBean FinalInspectionHandoffService handoff;
    @Test @WithMockUser(roles="QUALITY_SUPERVISOR") void qaCannotCompleteRepairs() throws Exception {
        mvc.perform(post("/api/quality-reworks/3/complete").contentType("application/json").content("{\"completionNotes\":\"Fixed\"}"))
            .andExpect(status().isForbidden()); verifyNoInteractions(reworks);
    }
    @Test @WithMockUser(roles="QUALITY_SUPERVISOR") void qaCannotSubmitProductionHandoff() throws Exception {
        mvc.perform(post("/api/production/final-inspection/prepare/12")).andExpect(status().isForbidden());verifyNoInteractions(handoff);
    }
    @Test @WithMockUser(roles="PRODUCTION_MANAGER") void productionCanSubmitHandoff() throws Exception {
        when(handoff.prepare(12L)).thenReturn(List.of(2L));
        mvc.perform(post("/api/production/final-inspection/prepare/12")).andExpect(status().isOk());verify(handoff).prepare(12L);
    }
    @Test @WithMockUser(roles="PRODUCTION_MANAGER") void productionCannotApproveQuality() throws Exception {
        mvc.perform(post("/api/quality-checks?stageId=2").contentType("application/json").content("{\"result\":\"PASSED\"}"))
            .andExpect(status().isForbidden());verifyNoInteractions(checks);
    }
    @Test @WithMockUser(roles="DELIVERY_DRIVER") void driverCannotReadQualityRecords() throws Exception {
        mvc.perform(get("/api/quality-checks")).andExpect(status().isForbidden());verifyNoInteractions(checks);
    }
}
