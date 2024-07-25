package com.streamsets.pipeline.api.service.dataformats;

import java.io.IOException;
import java.io.OutputStream;

public interface SdcRecordGeneratorService {
   DataGenerator getGenerator(OutputStream var1) throws IOException;
}
