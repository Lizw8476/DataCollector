package com.streamsets.pipeline.lib.io.fileref;

import com.codahale.metrics.Counter;
import com.codahale.metrics.Meter;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import java.io.IOException;
import java.text.DecimalFormat;
import java.util.Map;

final class MetricEnabledWrapperStream extends AbstractPrePostReadOperationPerformingStream {
   private final Meter dataThroughputMeterForCurrentStream;
   private final Meter dataTransferMeter;
   private final Counter remainingBytesCounter;
   private final Counter sentBytesCounter;
   private final Map gaugeStatisticsMap;
   private final long fileSize;
   private final long completedFileCount;
   private static final String[] UNITS = new String[]{"B", "KB", "MB", "GB", "TB"};
   private static final DecimalFormat df = new DecimalFormat("#.##");
   private static final String PER_SEC = "/s";
   private static final String PERCENT = "%";

   MetricEnabledWrapperStream(String id, long fileSize, ProtoConfigurableEntity.Context context, AutoCloseable stream) {
      super(stream);
      this.fileSize = fileSize;
      this.dataThroughputMeterForCurrentStream = new Meter();
      this.remainingBytesCounter = new Counter();
      this.sentBytesCounter = new Counter();
      this.remainingBytesCounter.inc(fileSize);
      FileRefUtil.initMetricsIfNeeded(context);
      this.dataTransferMeter = context.getMeter("transferRate");
      this.gaugeStatisticsMap = (Map)context.getGauge(FileRefUtil.fileStatisticGaugeName(context)).getValue();
      this.completedFileCount = (Long)this.gaugeStatisticsMap.get("Completed File Count");
      this.gaugeStatisticsMap.put("File", String.format("%s (%s)", id, convertBytesToDisplayFormat((double)fileSize)));
   }

   protected void performPreReadOperation(int bytesToBeRead) {
   }

   protected void performPostReadOperation(int bytesRead) {
      if (bytesRead > 0) {
         this.dataThroughputMeterForCurrentStream.mark((long)bytesRead);
         this.dataTransferMeter.mark((long)bytesRead);
         this.sentBytesCounter.inc((long)bytesRead);
         double sentBytes = (double)this.sentBytesCounter.getCount();
         this.remainingBytesCounter.dec((long)bytesRead);
         this.gaugeStatisticsMap.put("Transfer Rate", convertBytesToDisplayFormat(this.dataThroughputMeterForCurrentStream.getOneMinuteRate()) + "/s");
         this.gaugeStatisticsMap.put("Sent Bytes", String.format("%s (%s)", convertBytesToDisplayFormat(sentBytes), (long)Math.floor(sentBytes / (double)this.fileSize * 100.0) + "%"));
         this.gaugeStatisticsMap.put("Remaining Bytes", convertBytesToDisplayFormat((double)this.remainingBytesCounter.getCount()));
      }

   }

   static String convertBytesToDisplayFormat(double bytes) {
      int unitIdx = 0;

      double unitChangedBytes;
      for(unitChangedBytes = bytes; unitIdx < UNITS.length - 1 && Math.floor(unitChangedBytes / 1024.0) > 0.0; ++unitIdx) {
         unitChangedBytes /= 1024.0;
      }

      return df.format(unitChangedBytes) + " " + UNITS[unitIdx];
   }

   public void close() throws IOException {
      super.close();
      this.gaugeStatisticsMap.put("Completed File Count", this.completedFileCount + 1L);
   }
}
