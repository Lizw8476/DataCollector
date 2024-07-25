package com.streamsets.datacollector.antennadoctor;

import com.streamsets.datacollector.antennadoctor.engine.context.AntennaDoctorContext;
import com.streamsets.datacollector.antennadoctor.engine.context.AntennaDoctorStageContext;
import com.streamsets.datacollector.task.Task;
import com.streamsets.pipeline.api.ErrorCode;
import java.util.List;

public interface AntennaDoctorTask extends Task {
   AntennaDoctorContext getContext();

   List onStage(AntennaDoctorStageContext var1, Exception var2);

   List onStage(AntennaDoctorStageContext var1, ErrorCode var2, Object... var3);

   List onStage(AntennaDoctorStageContext var1, String var2);

   List onRest(ErrorCode var1, Object... var2);

   List onRest(Exception var1);

   List onValidation(AntennaDoctorStageContext var1, String var2, String var3, ErrorCode var4, Object... var5);
}
