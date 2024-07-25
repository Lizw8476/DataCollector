package com.streamsets.datacollector.util;

import com.streamsets.datacollector.activation.Activation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ActivationUtil {
   private static final Logger LOG = LoggerFactory.getLogger(ActivationUtil.class);
   public static String sparkMaxExecutorsParamName = "spark.maxExecutors";
   protected static int defaultMaxExecutors = 1;

   public static int getMaxExecutors(Activation activation) {
      int maxExecutors = defaultMaxExecutors;

      try {
         if (activation.isEnabled()) {
            if (activation.getInfo().isValid() && activation.getInfo().getAdditionalInfo().containsKey(sparkMaxExecutorsParamName)) {
               maxExecutors = Integer.parseInt(activation.getInfo().getAdditionalInfo().get(sparkMaxExecutorsParamName).toString());
            }
         } else {
            maxExecutors = -1;
         }
      } catch (NumberFormatException var3) {
         LOG.warn(String.format("Invalid Actiation Info at '%s':'%s'", sparkMaxExecutorsParamName, activation.getInfo().getAdditionalInfo().get(sparkMaxExecutorsParamName).toString()), var3.toString());
      }

      return maxExecutors;
   }
}
