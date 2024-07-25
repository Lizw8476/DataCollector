package com.streamsets.pipeline.stage.origin.jms;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import java.util.List;
import javax.jms.Message;

public interface JmsMessageConverter {
   List init(Source.Context var1);

   int convert(BatchMaker var1, Source.Context var2, String var3, Message var4) throws StageException;
}
