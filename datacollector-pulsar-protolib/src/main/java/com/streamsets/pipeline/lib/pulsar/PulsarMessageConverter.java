package com.streamsets.pipeline.lib.pulsar;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Source;
import java.util.List;
import org.apache.pulsar.client.api.Message;

public interface PulsarMessageConverter {
   List init(Source.Context var1);

   int convert(BatchMaker var1, Source.Context var2, String var3, Message var4);
}
