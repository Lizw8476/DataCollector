package com.streamsets.service.generator;

import com.streamsets.pipeline.api.base.BaseService;
import com.streamsets.pipeline.api.ext.ContextExtensions;
import com.streamsets.pipeline.api.service.ServiceDef;
import com.streamsets.pipeline.api.service.dataformats.DataGenerator;
import com.streamsets.pipeline.api.service.dataformats.SdcRecordGeneratorService;
import com.streamsets.pipeline.lib.generator.sdcrecord.SdcRecordDataGenerator;
import java.io.IOException;
import java.io.OutputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@ServiceDef(
   provides = SdcRecordGeneratorService.class,
   version = 1,
   upgrader = GeneratorUpgrader.class,
   label = "SDC_RECORD Generator"
)
public class SdcRecordGeneratorServiceImpl extends BaseService implements SdcRecordGeneratorService {
   private static final Logger LOG = LoggerFactory.getLogger(SdcRecordGeneratorServiceImpl.class);

   public DataGenerator getGenerator(OutputStream os) throws IOException {
      ContextExtensions extensions = (ContextExtensions)this.getContext();
      return new DataGeneratorServiceImpl.DataGeneratorWraper(new SdcRecordDataGenerator(extensions.createRecordWriter(os), extensions));
   }
}
