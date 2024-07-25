package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common;

import java.time.LocalDateTime;
import java.time.ZoneId;

public interface PostgresSQLCDCOrigin {
   ZoneId getZoneId();

   LocalDateTime getStartDate();
}
