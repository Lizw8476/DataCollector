package com.streamsets.pipeline.stage.pubsub.lib;

import java.util.concurrent.Callable;

public interface MessageProcessor extends Callable {
   void stop();
}
