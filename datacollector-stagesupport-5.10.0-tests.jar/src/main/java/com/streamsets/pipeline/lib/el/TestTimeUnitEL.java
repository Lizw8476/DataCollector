package com.streamsets.pipeline.lib.el;

import com.streamsets.pipeline.lib.el.TimeUnitEL.TimeUnitProvider;
import org.junit.Assert;
import org.junit.Test;

public class TestTimeUnitEL {
   @Test
   public void testMilliseconds() {
      long duration = 19L;
      Assert.assertEquals(duration, TimeUnitEL.milliseconds(duration));
   }

   @Test
   public void testSeconds() {
      long duration = 25L;
      Assert.assertEquals(duration, TimeUnitEL.seconds(duration));
   }

   @Test
   public void testToMilliseconds() {
      long duration = 19L;
      Assert.assertEquals(duration, TimeUnitEL.toMilliseconds(duration, TimeUnitProvider.MILLISECOND));
      Assert.assertEquals(duration * 1000L, TimeUnitEL.toMilliseconds(duration, TimeUnitProvider.SECOND));
      Assert.assertEquals(duration * 1000L * 60L, TimeUnitEL.toMilliseconds(duration, TimeUnitProvider.MINUTE));
      Assert.assertEquals(duration * 1000L * 60L * 60L, TimeUnitEL.toMilliseconds(duration, TimeUnitProvider.HOUR));
      Assert.assertEquals(duration * 1000L * 60L * 60L * 24L, TimeUnitEL.toMilliseconds(duration, TimeUnitProvider.DAY));
   }

   @Test
   public void testToSeconds() {
      long duration = 25L;
      Assert.assertEquals(duration, TimeUnitEL.toSeconds(duration, TimeUnitProvider.SECOND));
      Assert.assertEquals(duration * 60L, TimeUnitEL.toSeconds(duration, TimeUnitProvider.MINUTE));
      Assert.assertEquals(duration * 60L * 60L, TimeUnitEL.toSeconds(duration, TimeUnitProvider.HOUR));
      Assert.assertEquals(duration * 60L * 60L * 24L, TimeUnitEL.toSeconds(duration, TimeUnitProvider.DAY));
   }

   @Test
   public void testConvert() {
      long duration = 25L;
      Assert.assertEquals(duration, TimeUnitEL.convert(duration, TimeUnitProvider.MILLISECOND, TimeUnitProvider.MILLISECOND));
      Assert.assertEquals(duration * 1000L, TimeUnitEL.convert(duration, TimeUnitProvider.SECOND, TimeUnitProvider.MILLISECOND));
      Assert.assertEquals(duration * 1000L * 60L, TimeUnitEL.convert(duration, TimeUnitProvider.MINUTE, TimeUnitProvider.MILLISECOND));
      Assert.assertEquals(duration * 1000L * 60L * 60L, TimeUnitEL.convert(duration, TimeUnitProvider.HOUR, TimeUnitProvider.MILLISECOND));
      Assert.assertEquals(duration * 1000L * 60L * 60L * 24L, TimeUnitEL.convert(duration, TimeUnitProvider.DAY, TimeUnitProvider.MILLISECOND));
      Assert.assertEquals(duration, TimeUnitEL.convert(duration, TimeUnitProvider.SECOND, TimeUnitProvider.SECOND));
      Assert.assertEquals(duration * 60L, TimeUnitEL.convert(duration, TimeUnitProvider.MINUTE, TimeUnitProvider.SECOND));
      Assert.assertEquals(duration * 60L * 60L, TimeUnitEL.convert(duration, TimeUnitProvider.HOUR, TimeUnitProvider.SECOND));
      Assert.assertEquals(duration * 60L * 60L * 24L, TimeUnitEL.convert(duration, TimeUnitProvider.DAY, TimeUnitProvider.SECOND));
      Assert.assertEquals(duration, TimeUnitEL.convert(duration, TimeUnitProvider.MINUTE, TimeUnitProvider.MINUTE));
      Assert.assertEquals(duration * 60L, TimeUnitEL.convert(duration, TimeUnitProvider.HOUR, TimeUnitProvider.MINUTE));
      Assert.assertEquals(duration * 60L * 24L, TimeUnitEL.convert(duration, TimeUnitProvider.DAY, TimeUnitProvider.MINUTE));
      Assert.assertEquals(duration, TimeUnitEL.convert(duration, TimeUnitProvider.HOUR, TimeUnitProvider.HOUR));
      Assert.assertEquals(duration * 24L, TimeUnitEL.convert(duration, TimeUnitProvider.DAY, TimeUnitProvider.HOUR));
      Assert.assertEquals(duration, TimeUnitEL.convert(duration, TimeUnitProvider.DAY, TimeUnitProvider.DAY));
   }
}
