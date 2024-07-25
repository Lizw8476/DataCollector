package com.streamsets.pipeline.lib.datawarehouse.azure;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;
import com.streamsets.pipeline.stage.conf.datawarehouse.DataConfigs;
import com.streamsets.pipeline.stage.conf.datawarehouse.StageConfigs;
import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.QuoteMode;

public abstract class StageFileWriter {
   private final DataConfigs dataConfigs;
   private final StageConfigs stageConfigs;
   private final ByRefByteArrayOutputStream baos;

   public StageFileWriter(DataConfigs dataConfigs, StageConfigs stageConfigs) {
      this.dataConfigs = dataConfigs;
      this.stageConfigs = stageConfigs;
      this.baos = new ByRefByteArrayOutputStream();
   }

   protected StageConfigs getStageConfigs() {
      return this.stageConfigs;
   }

   private String getFileName() {
      return this.stageConfigs.getFilePath() + "/" + this.stageConfigs.getFilePrefix() + "-" + UUID.randomUUID().toString() + ".csv";
   }

   private CSVFormat getCSVFormat() {
      return CSVFormat.newFormat(this.dataConfigs.getColumnSeparator()).withRecordSeparator('\n').withTrim(this.dataConfigs.isTrimSpaces()).withQuote(this.dataConfigs.getQuoteChar()).withQuoteMode(QuoteMode.MINIMAL);
   }

   protected void serialize(List records, ByRefByteArrayOutputStream baos) throws StageException {
      Writer writer = new OutputStreamWriter(baos);
      Writer writer = new BufferedWriter(writer);

      try {
         CSVPrinter csvPrinter = new CSVPrinter(writer, this.getCSVFormat());

         try {
            Iterator var5 = records.iterator();

            while(var5.hasNext()) {
               Record record = (Record)var5.next();
               List fieldsRow = record.get().getValueAsList();
               List row = (List)fieldsRow.stream().map((f) -> {
                  return f.getValue().toString();
               }).collect(Collectors.toList());
               csvPrinter.printRecord(row);
            }
         } catch (Throwable var10) {
            try {
               csvPrinter.close();
            } catch (Throwable var9) {
               var10.addSuppressed(var9);
            }

            throw var10;
         }

         csvPrinter.close();
      } catch (IOException var11) {
         throw new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_06, new Object[]{var11});
      }
   }

   public String write(List records) throws StageException {
      this.baos.reset();
      this.serialize(records, this.baos);
      return this.upload(this.getFileName(), this.baos.getInternalBuffer(), 0, this.baos.size());
   }

   protected abstract String upload(String var1, byte[] var2, int var3, int var4) throws StageException;

   public abstract void remoteCleanUp(String var1) throws StageException;

   static class ByRefByteArrayOutputStream extends ByteArrayOutputStream {
      public ByRefByteArrayOutputStream() {
         super(1000000);
      }

      public byte[] getInternalBuffer() {
         return this.buf;
      }
   }
}
