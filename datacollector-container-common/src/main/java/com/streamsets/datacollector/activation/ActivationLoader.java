package com.streamsets.datacollector.activation;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;
import java.util.ServiceLoader;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ActivationLoader {
   private static final Logger LOG = LoggerFactory.getLogger(ActivationLoader.class);
   private final RuntimeInfo runtimeInfo;

   public ActivationLoader(RuntimeInfo runtimeInfo) {
      this.runtimeInfo = runtimeInfo;
   }

   public Activation getActivation() {
      ServiceLoader serviceLoader = ServiceLoader.load(Activation.class);
      List list = ImmutableList.copyOf(serviceLoader.iterator());
      Object activation;
      if (this.runtimeInfo.isDPMEnabled()) {
         activation = new NopActivation();
         LOG.debug("Control Hub is enabled, using {}", activation.getClass().getName());
      } else if (list.isEmpty()) {
         activation = new NopActivation();
         LOG.debug("No activation service available, using {}", activation.getClass().getName());
      } else {
         if (list.size() != 1) {
            List names = Lists.transform(list, (element) -> {
               return element.getClass().getName();
            });
            throw new RuntimeException(Utils.format("There cannot be more than one Activation service, found '{}': {}", new Object[]{list.size(), names}));
         }

         activation = (Activation)list.get(0);
         LOG.debug("Found activation service {}", activation.getClass().getName());
      }

      LOG.debug("Initializing");
      ((Activation)activation).init(this.runtimeInfo);
      LOG.debug("Initialized");
      if (((Activation)activation).isEnabled()) {
         Activation.Info info = ((Activation)activation).getInfo();
         if (!info.isValid()) {
            LOG.info("Activation enabled, activation is not valid");
         } else if (info.getExpiration() == -1L) {
            LOG.info("Activation enabled, activation is valid and it does not expire");
         } else {
            long daysToExpire = TimeUnit.MILLISECONDS.toDays(info.getExpiration() - System.currentTimeMillis());
            if (daysToExpire < 0L) {
               LOG.info("Bypass activation because SDC contains only basic stage libraries.");
            } else {
               LOG.info("Activation enabled, activation is valid and it expires in '{}' days", daysToExpire);
            }
         }
      } else {
         LOG.debug("Activation disabled");
      }

      return (Activation)activation;
   }
}
