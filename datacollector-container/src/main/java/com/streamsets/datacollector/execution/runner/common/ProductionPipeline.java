package com.streamsets.datacollector.execution.runner.common;

import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.execution.StateListener;
import com.streamsets.datacollector.metrics.MetricsConfigurator;
import com.streamsets.datacollector.restapi.bean.IssuesJson;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.datacollector.runner.PipelineRuntimeException;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.ErrorCodeException;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.datacollector.validation.Issue;
import com.streamsets.datacollector.validation.Issues;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.ClusterSource;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProductionPipeline {
   private static final Logger LOG = LoggerFactory.getLogger(ProductionPipeline.class);
   private final PipelineConfiguration pipelineConf;
   private final Pipeline pipeline;
   private final ProductionPipelineRunner pipelineRunner;
   private StateListener stateListener;
   private final String name;
   private final String rev;
   private final boolean isExecutingInSlave;
   private final boolean shouldRetry;
   private boolean executionFailed;

   public ProductionPipeline(String name, String rev, PipelineConfiguration pipelineConf, Configuration conf, Pipeline pipeline, boolean shouldRetry) {
      this.name = name;
      this.rev = rev;
      this.pipelineConf = pipelineConf;
      this.pipeline = pipeline;
      this.pipelineRunner = (ProductionPipelineRunner)pipeline.getRunner();
      ExecutionMode executionMode = ExecutionMode.valueOf(conf.get("pipeline.execution.mode", ExecutionMode.STANDALONE.name()));
      this.isExecutingInSlave = executionMode == ExecutionMode.SLAVE;
      this.shouldRetry = shouldRetry;
   }

   public StateListener getStatusListener() {
      return this.stateListener;
   }

   public void registerStatusListener(StateListener stateListener) {
      this.stateListener = stateListener;
   }

   private void stateChanged(PipelineStatus pipelineStatus, String message, Map attributes) throws PipelineRuntimeException {
      this.stateListener.stateChanged(pipelineStatus, message, attributes);
   }

   public void run() throws StageException, PipelineRuntimeException {
      boolean finishing = false;
      boolean errorWhileInitializing = false;
      boolean errorWhileRunning = false;
      Throwable runningException = null;
      boolean errorWhileDestroying = false;
      boolean isRecoverable = true;
      this.executionFailed = false;
      String runningErrorMsg = null;

      try {
         boolean var52 = false;

         try {
            var52 = true;
            LOG.debug("Initializing");
            List<Issue> issues = null;

            try {
               issues = this.getPipeline().init(true);
            } catch (Throwable var56) {
               if (!this.wasStopped()) {
                  runningErrorMsg = var56.toString();
                  LOG.warn("Error while starting: {}", var56.toString(), var56);
                  errorWhileInitializing = true;
                  this.stateChanged(PipelineStatus.STARTING_ERROR, var56.toString(), null);
               }

               throw new PipelineRuntimeException(ContainerError.CONTAINER_0702, new Object[]{var56.toString(), var56});
            }

            HashMap extraAttributes;
            if (!issues.isEmpty()) {
               LOG.info("Stopped due to validation error");
               issues.forEach((i) -> {
                  LOG.info("\tValidation issue: {}", i.getMessage());
               });
               PipelineRuntimeException e = new PipelineRuntimeException(ContainerError.CONTAINER_0800, new Object[]{issues.size(), ((Issue)issues.get(0)).getMessage()});
               extraAttributes = new HashMap();
               extraAttributes.put("issues", new IssuesJson(new Issues(issues)));
               extraAttributes.put("ANTENNA_DOCTOR_MESSAGES", ((Issue)issues.get(0)).getAntennaDoctorMessages());
               extraAttributes.put("ERROR_CODE", e.getErrorCode());
               extraAttributes.put("ERROR_MESSAGE", e.getMessage());
               extraAttributes.put("ERROR_STACKTRACE", ErrorMessage.toStackTrace(e));
               runningErrorMsg = ((Issue)issues.get(0)).getMessage();
               this.stateChanged(PipelineStatus.STARTING_ERROR, runningErrorMsg, extraAttributes);
               errorWhileInitializing = true;
               this.getPipeline().errorNotification(e);
               throw e;
            }

            try {
               this.stateChanged(PipelineStatus.RUNNING, null, null);
               LOG.debug("Running");
               this.pipeline.run();
               if (!this.wasStopped()) {
                  LOG.debug("Finishing");
                  this.stateChanged(PipelineStatus.FINISHING, null, null);
                  finishing = true;
                  var52 = false;
               } else {
                  var52 = false;
               }
            } catch (Throwable var55) {
               if (!this.wasStopped()) {
                  runningErrorMsg = var55.toString();
                  LOG.warn("Error while running: {}", runningErrorMsg, var55);
                  extraAttributes = new HashMap();
                  if (var55 instanceof StageException) {
                     extraAttributes.put("ANTENNA_DOCTOR_MESSAGES", ((StageException)var55).getAntennaDoctorMessages());
                     extraAttributes.put("ERROR_CODE", ((StageException)var55).getErrorCode());
                     runningErrorMsg = var55.getMessage();
                  } else if (var55 instanceof ErrorCodeException) {
                     extraAttributes.put("ERROR_CODE", ((ErrorCodeException)var55).getErrorCode());
                  }

                  extraAttributes.put("ERROR_MESSAGE", var55.getMessage());
                  extraAttributes.put("ERROR_STACKTRACE", ErrorMessage.toStackTrace(var55));
                  this.stateChanged(PipelineStatus.RUNNING_ERROR, runningErrorMsg, extraAttributes);
                  errorWhileRunning = true;
                  runningException = var55;
                  isRecoverable = this.isRecoverableThrowable(var55);
               }

               throw var55;
            }
         } finally {
            if (var52) {
               LOG.debug("Destroying");
               boolean var43 = false;

               try {
                  var43 = true;
                  PipelineStopReason stopReason;
                  if (!errorWhileRunning && !errorWhileInitializing) {
                     if (this.wasStopped()) {
                        stopReason = PipelineStopReason.USER_ACTION;
                     } else {
                        stopReason = PipelineStopReason.FINISHED;
                     }
                  } else {
                     stopReason = PipelineStopReason.FAILURE;
                  }

                  this.pipeline.destroy(true, stopReason);
                  var43 = false;
               } catch (Throwable var53) {
                  LOG.warn("Error while calling destroy: " + var53.toString(), var53);
                  this.stateChanged(PipelineStatus.STOPPING_ERROR, var53.toString(), null);
                  errorWhileDestroying = true;
                  if (runningErrorMsg == null) {
                     runningErrorMsg = var53.toString();
                  }

                  throw var53;
               } finally {
                  if (var43) {
                     if (!errorWhileInitializing && !errorWhileRunning && !errorWhileDestroying) {
                        if (finishing) {
                           LOG.debug("Finished");
                           this.stateChanged(PipelineStatus.FINISHED, null, null);
                        }
                     } else {
                        boolean retry = true;
                        if (errorWhileRunning && runningException instanceof OnRecordErrorException) {
                           retry = false;
                        }

                        this.executionFailed = true;
                        if (this.shouldRetry && retry && !this.isExecutingInSlave && isRecoverable && !this.wasStopped()) {
                           this.stateChanged(PipelineStatus.RETRY, runningErrorMsg, null);
                        } else if (errorWhileInitializing) {
                           this.stateChanged(PipelineStatus.START_ERROR, runningErrorMsg, null);
                        } else if (errorWhileRunning) {
                           this.stateChanged(PipelineStatus.RUN_ERROR, runningErrorMsg, null);
                        } else if (errorWhileDestroying) {
                           this.stateChanged(PipelineStatus.STOP_ERROR, runningErrorMsg, null);
                        }
                     }

                     if (this.isExecutingInSlave) {
                        LOG.debug("Calling cluster source post destroy");
                        ((ClusterSource)this.pipeline.getSource()).postDestroy();
                     }

                  }
               }

               if (!errorWhileInitializing && !errorWhileRunning && !errorWhileDestroying) {
                  if (finishing) {
                     LOG.debug("Finished");
                     this.stateChanged(PipelineStatus.FINISHED, null, null);
                  }
               } else {
                  boolean retry = true;
                  if (errorWhileRunning && runningException instanceof OnRecordErrorException) {
                     retry = false;
                  }

                  this.executionFailed = true;
                  if (this.shouldRetry && retry && !this.isExecutingInSlave && isRecoverable && !this.wasStopped()) {
                     this.stateChanged(PipelineStatus.RETRY, runningErrorMsg, null);
                  } else if (errorWhileInitializing) {
                     this.stateChanged(PipelineStatus.START_ERROR, runningErrorMsg, null);
                  } else if (errorWhileRunning) {
                     this.stateChanged(PipelineStatus.RUN_ERROR, runningErrorMsg, null);
                  } else if (errorWhileDestroying) {
                     this.stateChanged(PipelineStatus.STOP_ERROR, runningErrorMsg, null);
                  }
               }

               if (this.isExecutingInSlave) {
                  LOG.debug("Calling cluster source post destroy");
                  ((ClusterSource)this.pipeline.getSource()).postDestroy();
               }

            }
         }

         LOG.debug("Destroying");
         boolean var34 = false;

         try {
            var34 = true;
            PipelineStopReason stopReason;
            if (!errorWhileRunning && !errorWhileInitializing) {
               if (this.wasStopped()) {
                  stopReason = PipelineStopReason.USER_ACTION;
               } else {
                  stopReason = PipelineStopReason.FINISHED;
               }
            } else {
               stopReason = PipelineStopReason.FAILURE;
            }

            this.pipeline.destroy(true, stopReason);
            var34 = false;
         } catch (Throwable var58) {
            LOG.warn("Error while calling destroy: " + var58.toString(), var58);
            this.stateChanged(PipelineStatus.STOPPING_ERROR, var58.toString(), null);
            errorWhileDestroying = true;
            if (runningErrorMsg == null) {
               runningErrorMsg = var58.toString();
            }

            throw var58;
         } finally {
            if (var34) {
               if (!errorWhileInitializing && !errorWhileRunning && !errorWhileDestroying) {
                  if (finishing) {
                     LOG.debug("Finished");
                     this.stateChanged(PipelineStatus.FINISHED, null, null);
                  }
               } else {
                  boolean retry = true;
                  if (errorWhileRunning && runningException instanceof OnRecordErrorException) {
                     retry = false;
                  }

                  this.executionFailed = true;
                  if (this.shouldRetry && retry && !this.isExecutingInSlave && isRecoverable && !this.wasStopped()) {
                     this.stateChanged(PipelineStatus.RETRY, runningErrorMsg, null);
                  } else if (errorWhileInitializing) {
                     this.stateChanged(PipelineStatus.START_ERROR, runningErrorMsg, null);
                  } else if (errorWhileRunning) {
                     this.stateChanged(PipelineStatus.RUN_ERROR, runningErrorMsg, null);
                  } else if (errorWhileDestroying) {
                     this.stateChanged(PipelineStatus.STOP_ERROR, runningErrorMsg, null);
                  }
               }

               if (this.isExecutingInSlave) {
                  LOG.debug("Calling cluster source post destroy");
                  ((ClusterSource)this.pipeline.getSource()).postDestroy();
               }

            }
         }

         if (!errorWhileInitializing && !errorWhileRunning && !errorWhileDestroying) {
            if (finishing) {
               LOG.debug("Finished");
               this.stateChanged(PipelineStatus.FINISHED, null, null);
            }
         } else {
            boolean retry = true;
            if (errorWhileRunning && runningException instanceof OnRecordErrorException) {
               retry = false;
            }

            this.executionFailed = true;
            if (this.shouldRetry && retry && !this.isExecutingInSlave && isRecoverable && !this.wasStopped()) {
               this.stateChanged(PipelineStatus.RETRY, runningErrorMsg, null);
            } else if (errorWhileInitializing) {
               this.stateChanged(PipelineStatus.START_ERROR, runningErrorMsg, null);
            } else if (errorWhileRunning) {
               this.stateChanged(PipelineStatus.RUN_ERROR, runningErrorMsg, null);
            } else if (errorWhileDestroying) {
               this.stateChanged(PipelineStatus.STOP_ERROR, runningErrorMsg, null);
            }
         }

         if (this.isExecutingInSlave) {
            LOG.debug("Calling cluster source post destroy");
            ((ClusterSource)this.pipeline.getSource()).postDestroy();
         }
      } finally {
         MetricsConfigurator.cleanUpJmxMetrics(this.name, this.rev);
      }

   }

   private boolean isRecoverableThrowable(Throwable e) {
      return !(e instanceof Error);
   }

   public PipelineConfiguration getPipelineConf() {
      return this.pipelineConf;
   }

   public Pipeline getPipeline() {
      return this.pipeline;
   }

   public void stop() throws PipelineException {
      this.pipelineRunner.stop();
      this.pipeline.stop();
   }

   public boolean wasStopped() {
      return this.pipelineRunner.wasStopped();
   }

   public boolean isExecutionFailed() {
      return this.executionFailed;
   }

   public Map getCommittedOffsets() {
      return this.pipelineRunner.getCommittedOffsets();
   }

   public void captureSnapshot(String snapshotName, int batchSize, int batches) {
      this.pipelineRunner.capture(snapshotName, batchSize, batches);
   }

   public void cancelSnapshot(String snapshotName) throws PipelineException {
      this.pipelineRunner.cancelSnapshot(snapshotName);
   }

   public List getErrorRecords(String instanceName, int size) {
      return this.pipelineRunner.getErrorRecords(instanceName, size);
   }

   public List getErrorMessages(String instanceName, int size) {
      return this.pipelineRunner.getErrorMessages(instanceName, size);
   }

   public long getLastBatchTime() {
      return this.pipelineRunner.getOffSetTracker().getLastBatchTime();
   }

   public void setThreadHealthReporter(ThreadHealthReporter threadHealthReporter) {
      this.pipelineRunner.setThreadHealthReporter(threadHealthReporter);
   }
}
