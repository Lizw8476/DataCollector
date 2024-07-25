package com.streamsets.datacollector.execution;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.alerts.AlertEventListener;
import com.streamsets.datacollector.execution.alerts.AlertInfo;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.metrics.MetricsEventListener;
import com.streamsets.datacollector.restapi.bean.BeanHelper;
import com.streamsets.dc.execution.manager.standalone.ThreadUsage;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EventListenerManager {
   private static final Logger LOG = LoggerFactory.getLogger(EventListenerManager.class);
   private final Map metricsEventListenerMap = new HashMap();
   private final List stateEventListenerList = new ArrayList();
   private final List alertEventListenerList = new ArrayList();

   public void addStateEventListener(StateEventListener stateEventListener) {
      synchronized(this.stateEventListenerList) {
         this.stateEventListenerList.add(stateEventListener);
      }
   }

   public List getStateEventListenerList() {
      return ImmutableList.copyOf(this.stateEventListenerList);
   }

   public void removeStateEventListener(StateEventListener stateEventListener) {
      synchronized(this.stateEventListenerList) {
         this.stateEventListenerList.remove(stateEventListener);
      }
   }

   public void addMetricsEventListener(String pipelineName, MetricsEventListener metricsEventListener) {
      synchronized(this.metricsEventListenerMap) {
         List metricsEventListeners = (List)this.metricsEventListenerMap.get(pipelineName);
         if (metricsEventListeners == null) {
            metricsEventListeners = new ArrayList();
            this.metricsEventListenerMap.put(pipelineName, metricsEventListeners);
         }

         ((List)metricsEventListeners).add(metricsEventListener);
      }
   }

   public void removeMetricsEventListener(String pipelineName, MetricsEventListener metricsEventListener) {
      synchronized(this.metricsEventListenerMap) {
         if (this.metricsEventListenerMap.containsKey(pipelineName)) {
            ((List)this.metricsEventListenerMap.get(pipelineName)).remove(metricsEventListener);
         }

      }
   }

   public void addAlertEventListener(AlertEventListener alertEventListener) {
      synchronized(this.alertEventListenerList) {
         this.alertEventListenerList.add(alertEventListener);
      }
   }

   public void removeAlertEventListener(AlertEventListener alertEventListener) {
      synchronized(this.alertEventListenerList) {
         this.alertEventListenerList.remove(alertEventListener);
      }
   }

   public boolean hasMetricEventListeners(String pipelineName) {
      return this.metricsEventListenerMap.get(pipelineName) != null && ((List)this.metricsEventListenerMap.get(pipelineName)).size() > 0;
   }

   public void broadcastAlerts(AlertInfo alertInfo) {
      if (this.alertEventListenerList.size() > 0) {
         try {
            ArrayList alertEventListenerListCopy;
            synchronized(this.alertEventListenerList) {
               alertEventListenerListCopy = new ArrayList(this.alertEventListenerList);
            }

            ObjectMapper objectMapper = ObjectMapperFactory.get();
            String ruleDefinitionJSONStr = objectMapper.writer().writeValueAsString(alertInfo);
            Iterator var5 = alertEventListenerListCopy.iterator();

            while(var5.hasNext()) {
               AlertEventListener alertEventListener = (AlertEventListener)var5.next();

               try {
                  alertEventListener.notification(ruleDefinitionJSONStr);
               } catch (Exception var8) {
                  LOG.warn("Error while notifying alerts, {}", var8.toString(), var8);
               }
            }
         } catch (JsonProcessingException var10) {
            LOG.warn("Error while broadcasting alerts, {}", var10.toString(), var10);
         }
      }

   }

   public void broadcastStateChange(PipelineState fromState, PipelineState toState, ThreadUsage threadUsage, Map offset) {
      if (this.stateEventListenerList.size() > 0) {
         ArrayList stateEventListenerListCopy;
         synchronized(this.stateEventListenerList) {
            stateEventListenerListCopy = new ArrayList(this.stateEventListenerList);
         }

         try {
            ObjectMapper objectMapper = ObjectMapperFactory.get();
            String toStateJson = objectMapper.writer().writeValueAsString(BeanHelper.wrapPipelineState(toState, true));
            Iterator var8 = stateEventListenerListCopy.iterator();

            while(var8.hasNext()) {
               StateEventListener stateEventListener = (StateEventListener)var8.next();

               try {
                  stateEventListener.onStateChange(fromState, toState, toStateJson, threadUsage, offset);
               } catch (Exception var11) {
                  LOG.warn("Error while broadcasting Pipeline State, {}", var11.toString(), var11);
               }
            }
         } catch (JsonProcessingException var13) {
            LOG.warn("Error while broadcasting Pipeline State, {}", var13.toString(), var13);
         }
      }

   }

   public void broadcastMetrics(String pipelineName, String metricsJSONStr) {
      if (this.metricsEventListenerMap.containsKey(pipelineName) && ((List)this.metricsEventListenerMap.get(pipelineName)).size() > 0) {
         ArrayList metricsEventListenerListCopy;
         synchronized(this.metricsEventListenerMap) {
            metricsEventListenerListCopy = new ArrayList((Collection)this.metricsEventListenerMap.get(pipelineName));
         }

         Iterator var4 = metricsEventListenerListCopy.iterator();

         while(var4.hasNext()) {
            MetricsEventListener metricsEventListener = (MetricsEventListener)var4.next();

            try {
               metricsEventListener.notification(metricsJSONStr);
            } catch (Exception var7) {
               LOG.warn("Error while notifying metrics, {}", var7.toString(), var7);
            }
         }
      }

   }
}
