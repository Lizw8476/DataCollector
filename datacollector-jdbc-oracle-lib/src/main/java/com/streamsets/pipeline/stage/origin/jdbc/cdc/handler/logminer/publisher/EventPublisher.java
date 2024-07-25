package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.publisher;

import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.LogMinerEventType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.MinedTableEventAction;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.MinedTableEventOrigin;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.MinedTableEventTask;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.StageError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableObject;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface EventPublisher {
   void composeEvent(OracleCDCOriginRealm var1) throws StageError;

   EventRecord composeEvent(LogMinerEventType var1);

   EventRecord composeEvent(MinedTableEventTask var1, MinedTableEventAction var2, MinedTableEventOrigin var3, String var4, LocalDateTime var5, BigDecimal var6, TableObject var7);
}
