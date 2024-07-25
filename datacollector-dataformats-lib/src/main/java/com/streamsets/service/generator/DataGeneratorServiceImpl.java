package com.streamsets.service.generator;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.BaseService;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.service.ServiceDef;
import com.streamsets.pipeline.api.service.dataformats.DataFormatGeneratorService;
import com.streamsets.pipeline.api.service.dataformats.DataGenerator;
import com.streamsets.pipeline.api.service.dataformats.DataGeneratorException;
import com.streamsets.pipeline.api.service.dataformats.WholeFileChecksumAlgorithm;
import com.streamsets.pipeline.api.service.dataformats.WholeFileExistsAction;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;
import com.streamsets.service.lib.ShimUtil;
import java.io.IOException;
import java.io.OutputStream;
import java.util.LinkedList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@ServiceDef(
   provides = DataFormatGeneratorService.class,
   version = 3,
   upgrader = GeneratorUpgrader.class,
   upgraderDef = "upgrader/DataFormatGeneratorUpgrader.yaml",
   label = "DataFormat Generator"
)
@ConfigGroups(Groups.class)
public class DataGeneratorServiceImpl extends BaseService implements DataFormatGeneratorService {
   private static final Logger LOG = LoggerFactory.getLogger(DataGeneratorServiceImpl.class);
   @ConfigDef(
      type = Type.RUNTIME,
      required = false,
      label = "List of formats that should be displayed to the user."
   )
   public String displayFormats = "";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      description = "Data Format",
      displayPosition = 1,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(
      value = DataFormatChooserValues.class,
      filteringConfig = "displayFormats"
   )
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataGeneratorFormatConfig dataGeneratorFormatConfig;

   public List init() {
      LOG.debug("Initializing dataformat service.");
      List issues = new LinkedList();
      this.dataGeneratorFormatConfig.init(this.getContext(), this.dataFormat, "DATA_FORMAT", "dataGeneratorFormatConfig.", issues);
      return issues;
   }

   public void destroy() {
      LOG.debug("Destroying DataFormat service.");
   }

   public DataGenerator getGenerator(OutputStream os) throws IOException {
      return new DataGeneratorWraper(this.dataGeneratorFormatConfig.getDataGeneratorFactory().getGenerator(os));
   }

   public boolean isPlainTextCompatible() {
      return this.dataFormat == DataFormat.TEXT || this.dataFormat == DataFormat.JSON || this.dataFormat == DataFormat.DELIMITED || this.dataFormat == DataFormat.XML;
   }

   public String getCharset() {
      return this.dataGeneratorFormatConfig.charset;
   }

   public String getFileFormat() {
      return this.dataFormat.toString();
   }

   public boolean isWholeFileFormat() {
      return this.dataFormat == DataFormat.WHOLE_FILE;
   }

   public String wholeFileFilename(Record record) throws StageException {
      ELEval eval = this.getContext().createELEval("fileNameEL");
      ELVars vars = this.getContext().createELVars();
      RecordEL.setRecordInContext(vars, record);
      return (String)eval.eval(vars, this.dataGeneratorFormatConfig.fileNameEL, String.class);
   }

   public WholeFileExistsAction wholeFileExistsAction() {
      return this.dataGeneratorFormatConfig.wholeFileExistsAction.toApi();
   }

   public boolean wholeFileIncludeChecksumInTheEvents() {
      return this.dataGeneratorFormatConfig.includeChecksumInTheEvents;
   }

   public WholeFileChecksumAlgorithm wholeFileChecksumAlgorithm() {
      return this.dataGeneratorFormatConfig.checksumAlgorithm.toApi();
   }

   public static class DataGeneratorWraper implements DataGenerator {
      private final com.streamsets.pipeline.lib.generator.DataGenerator generator;

      DataGeneratorWraper(com.streamsets.pipeline.lib.generator.DataGenerator generator) {
         this.generator = generator;
      }

      public void write(Record record) throws IOException, DataGeneratorException {
         try {
            this.generator.write(record);
         } catch (com.streamsets.pipeline.lib.generator.DataGeneratorException var3) {
            throw ShimUtil.convert(var3);
         }
      }

      public void flush() throws IOException {
         this.generator.flush();
      }

      public void close() throws IOException {
         this.generator.close();
      }
   }
}
