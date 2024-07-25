package com.streamsets.datacollector.pipeline.executor.spark;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.el.ELEvalException;
import java.util.List;
import org.apache.spark.launcher.SparkAppHandle;

public interface AppLauncher {
   List init(Stage.Context var1, SparkExecutorConfigBean var2);

   SparkAppHandle launchApp(Record var1) throws ApplicationLaunchFailureException, ELEvalException;

   boolean waitForCompletion() throws InterruptedException;

   void close();
}
