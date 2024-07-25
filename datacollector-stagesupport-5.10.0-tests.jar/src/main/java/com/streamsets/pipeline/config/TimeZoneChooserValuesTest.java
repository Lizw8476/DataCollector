package com.streamsets.pipeline.config;

import java.time.ZoneId;
import org.junit.Assert;
import org.junit.Test;

public class TimeZoneChooserValuesTest {
   @Test
   public void getLabelForTimeZoneId() {
      Assert.assertEquals("-07:00 MT (America/Phoenix)", TimeZoneChooserValues.getLabelForTimeZoneId(ZoneId.of("America/Phoenix")));
      Assert.assertEquals("+00:00 UTC (UTC)", TimeZoneChooserValues.getLabelForTimeZoneId(ZoneId.of("UTC")));
   }
}
