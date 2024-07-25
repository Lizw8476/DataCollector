package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.ErrorCode;
import java.util.Collections;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LocalizableMessage implements LocalizableString {
   private static final Logger LOG = LoggerFactory.getLogger(LocalizableMessage.class);
   private static final Object[] NULL_ONE_ARG = new Object[]{null};
   private static final Set MISSING_BUNDLE_WARNS = Collections.newSetFromMap(new ConcurrentHashMap());
   private static final Set MISSING_KEY_WARNS = Collections.newSetFromMap(new ConcurrentHashMap());
   private final ClassLoader classLoader;
   private final String bundle;
   private final String errorCode;
   private final String humanReadableMessage;
   private String technicalMessage;
   private String remediationSteps;
   private final Object[] args;

   public LocalizableMessage(ClassLoader classLoader, String bundle, String id, String defaultTemplate, Object[] args) {
      this.technicalMessage = "";
      this.remediationSteps = "";
      this.classLoader = (ClassLoader)Utils.checkNotNull(classLoader, "classLoader");
      this.bundle = bundle;
      this.errorCode = id;
      this.humanReadableMessage = defaultTemplate;
      this.args = args != null ? args : NULL_ONE_ARG;
      LOG.trace("LocalizableMessage localizing [name key classloader value] '{}' '{}' '{}' \"{}\"", bundle, id, this.classLoader, this.humanReadableMessage.replaceAll("\n", ""));
   }

   public LocalizableMessage(ClassLoader classLoader, String bundle, ErrorCode errorCode, Object[] args) {
      this.technicalMessage = "";
      this.remediationSteps = "";
      this.classLoader = (ClassLoader)Utils.checkNotNull(classLoader, "classLoader");
      this.bundle = bundle;
      this.errorCode = errorCode.getCode();
      this.humanReadableMessage = errorCode.getMessage();
      this.technicalMessage = errorCode.getTechnicalMessage();
      this.remediationSteps = errorCode.getRemediationSteps();
      this.args = args != null ? args : NULL_ONE_ARG;
//      LOG.trace("LocalizableMessage localizing ErrorCode [name classloader key value] '{}' '{}' '{}' \"{}\"", bundle, errorCode.getMessage(), this.classLoader.getParent(), this.classLoader.getClass(), this.humanReadableMessage);
   }

   public LocalizableMessage(String bundle, String id, String defaultTemplate, Object[] args) {
      this(Thread.currentThread().getContextClassLoader(), bundle, id, defaultTemplate, args);
   }

   public String getNonLocalized() {
      return Utils.format(this.humanReadableMessage, this.args);
   }

   public String getLocalized() {
      String templateToUse = this.humanReadableMessage;
      if (this.bundle != null) {
         Locale locale = LocaleInContext.get();
         if (locale != null) {
            try {
               ResourceBundle rb = ResourceBundle.getBundle(this.bundle, locale, this.classLoader);
               if (rb.containsKey(this.errorCode)) {
                  templateToUse = rb.getString(this.errorCode);
               } else if (!MISSING_KEY_WARNS.contains(this.bundle + " " + this.errorCode)) {
                  MISSING_KEY_WARNS.add(this.bundle + " " + this.errorCode);
//                  LOG.warn("ResourceBundle '{}' does not have key '{}' via ClassLoader '{}'", this.bundle, this.errorCode, this.classLoader);
                  LOG.warn("ResourceBundle Key not found [name key classloader value] '{}' '{}' '{}' \"{}\"", this.bundle, this.errorCode, this.classLoader, this.humanReadableMessage);
               }
            } catch (MissingResourceException var4) {
               if (!MISSING_BUNDLE_WARNS.contains(this.bundle)) {
                  MISSING_BUNDLE_WARNS.add(this.bundle);
                  //LOG.trace((String)"ResourceBundle '{}' not found via ClassLoader '{}'", (Object)this.bundle, (Object)this.classLoader);
                  LOG.warn("ResourceBundle File not found via ClassLoader [name key classloader value] '{}' '{}' '{}' \"{}\"", this.bundle, this.errorCode, this.classLoader, this.humanReadableMessage);
               }
            }
         }
      }

      return Utils.format(templateToUse, this.args);
   }

   public String getHumanReadableMessage() {
      return Utils.format(this.humanReadableMessage, this.args);
   }

   public String getErrorCode() {
      return this.errorCode;
   }

   public String getTechnicalMessage() {
      return Utils.format(this.technicalMessage, this.args);
   }

   public String getRemediationSteps() {
      return this.remediationSteps;
   }

   public String toString() {
      return this.getNonLocalized();
   }
}
