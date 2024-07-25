package com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.definition.OracleCDCOrigin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.Marker;
import org.slf4j.event.Level;

public enum LogVault {
   $root(LoggerFactory.getLogger(OracleCDCOrigin.class)),
   $archivedredolog(LoggerFactory.getLogger(OracleCDCOrigin.class.getName() + ".archivedredolog")),
   $connection(LoggerFactory.getLogger(OracleCDCOrigin.class.getName() + ".connection")),
   $ddlparser(LoggerFactory.getLogger(OracleCDCOrigin.class.getName() + ".ddlparser")),
   $dictionary(LoggerFactory.getLogger(OracleCDCOrigin.class.getName() + ".dictionary")),
   $dmlparser(LoggerFactory.getLogger(OracleCDCOrigin.class.getName() + ".dmlparser")),
   $driver(LoggerFactory.getLogger(OracleCDCOrigin.class.getName() + ".driver")),
   $eviction(LoggerFactory.getLogger(OracleCDCOrigin.class.getName() + ".eviction")),
   $fetch(LoggerFactory.getLogger(OracleCDCOrigin.class.getName() + ".fetch")),
   $logminer(LoggerFactory.getLogger(OracleCDCOrigin.class.getName() + ".logminer")),
   $offset(LoggerFactory.getLogger(OracleCDCOrigin.class.getName() + ".offset")),
   $onlineredolog(LoggerFactory.getLogger(OracleCDCOrigin.class.getName() + ".onlineredolog")),
   $onlineredologfile(LoggerFactory.getLogger(OracleCDCOrigin.class.getName() + ".onlineredologfile")),
   $oracle(LoggerFactory.getLogger(OracleCDCOrigin.class.getName() + ".oracle")),
   $redolog(LoggerFactory.getLogger(OracleCDCOrigin.class.getName() + ".redolog")),
   $resilience(LoggerFactory.getLogger(OracleCDCOrigin.class.getName() + ".resilience")),
   $rows(LoggerFactory.getLogger(OracleCDCOrigin.class.getName() + ".rows")),
   $standby(LoggerFactory.getLogger(OracleCDCOrigin.class.getName() + ".standby")),
   $statement(LoggerFactory.getLogger(OracleCDCOrigin.class.getName() + ".statement")),
   $transaction(LoggerFactory.getLogger(OracleCDCOrigin.class.getName() + ".transaction")),
   $window(LoggerFactory.getLogger(OracleCDCOrigin.class.getName() + ".window"));

   private final Logger logger;

   private LogVault(Logger logger) {
      this.logger = logger;
   }

   public static void log(LogVault vault, Level level, String message) {
      if ($root.logger.isEnabledForLevel(level)) {
         $root.logger.atLevel(level).log(message);
      } else {
         vault.logger.atLevel(level).log(message);
      }

   }

   public static void log(LogVault vault, Level level, String format, Object argument) {
      if ($root.logger.isEnabledForLevel(level)) {
         $root.logger.atLevel(level).log(format, argument);
      } else {
         vault.logger.atLevel(level).log(format, argument);
      }

   }

   public static void log(LogVault vault, Level level, String format, Object firstArgument, Object secondArgument) {
      if ($root.logger.isEnabledForLevel(level)) {
         $root.logger.atLevel(level).log(format, firstArgument, secondArgument);
      } else {
         vault.logger.atLevel(level).log(format, firstArgument, secondArgument);
      }

   }

   public static void log(LogVault vault, Level level, String format, Object... arguments) {
      if ($root.logger.isEnabledForLevel(level)) {
         $root.logger.atLevel(level).log(format, arguments);
      } else {
         vault.logger.atLevel(level).log(format, arguments);
      }

   }

   public static void log(LogVault vault, Level level, String message, Throwable throwable) {
      if ($root.logger.isEnabledForLevel(level)) {
         $root.logger.atLevel(level).log(message, throwable);
      } else {
         vault.logger.atLevel(level).log(message, throwable);
      }

   }

   public static void log(Level level, String message) {
      $root.logger.atLevel(level).log(message);
   }

   public static void log(Level level, String format, Object argument) {
      $root.logger.atLevel(level).log(format, argument);
   }

   public static void log(Level level, String format, Object firstArgument, Object secondArgument) {
      $root.logger.atLevel(level).log(format, firstArgument, secondArgument);
   }

   public static void log(Level level, String format, Object... arguments) {
      $root.logger.atLevel(level).log(format, arguments);
   }

   public static void log(Level level, String message, Throwable throwable) {
      $root.logger.atLevel(level).log(message, throwable);
   }

   public static void trace(LogVault vault, String message) {
      if ($root.logger.isTraceEnabled()) {
         $root.logger.trace(message);
      } else {
         vault.logger.trace(message);
      }

   }

   public static void trace(LogVault vault, String format, Object argument) {
      if ($root.logger.isTraceEnabled()) {
         $root.logger.trace(format, argument);
      } else {
         vault.logger.trace(format, argument);
      }

   }

   public static void trace(LogVault vault, String format, Object firstArgument, Object secondArgument) {
      if ($root.logger.isTraceEnabled()) {
         $root.logger.trace(format, firstArgument, secondArgument);
      } else {
         vault.logger.trace(format, firstArgument, secondArgument);
      }

   }

   public static void trace(LogVault vault, String format, Object... arguments) {
      if ($root.logger.isTraceEnabled()) {
         $root.logger.trace(format, arguments);
      } else {
         vault.logger.trace(format, arguments);
      }

   }

   public static void trace(LogVault vault, String message, Throwable throwable) {
      if ($root.logger.isTraceEnabled()) {
         $root.logger.trace(message, throwable);
      } else {
         vault.logger.trace(message, throwable);
      }

   }

   public static void trace(LogVault vault, Marker marker, String message) {
      if ($root.logger.isTraceEnabled()) {
         $root.logger.trace(marker, message);
      } else {
         vault.logger.trace(marker, message);
      }

   }

   public static void trace(LogVault vault, Marker marker, String format, Object argument) {
      if ($root.logger.isTraceEnabled()) {
         $root.logger.trace(marker, format, argument);
      } else {
         vault.logger.trace(marker, format, argument);
      }

   }

   public static void trace(LogVault vault, Marker marker, String format, Object firstArgument, Object secondArgument) {
      if ($root.logger.isTraceEnabled()) {
         $root.logger.trace(marker, format, firstArgument, secondArgument);
      } else {
         vault.logger.trace(marker, format, firstArgument, secondArgument);
      }

   }

   public static void trace(LogVault vault, Marker marker, String format, Object... arguments) {
      if ($root.logger.isTraceEnabled()) {
         $root.logger.trace(marker, format, arguments);
      } else {
         vault.logger.trace(marker, format, arguments);
      }

   }

   public static void trace(LogVault vault, Marker marker, String message, Throwable throwable) {
      if ($root.logger.isTraceEnabled()) {
         $root.logger.trace(marker, message, throwable);
      } else {
         vault.logger.trace(marker, message, throwable);
      }

   }

   public static void trace(String message) {
      $root.logger.trace(message);
   }

   public static void trace(String format, Object argument) {
      $root.logger.trace(format, argument);
   }

   public static void trace(String format, Object firstArgument, Object secondArgument) {
      $root.logger.trace(format, firstArgument, secondArgument);
   }

   public static void trace(String format, Object... arguments) {
      $root.logger.trace(format, arguments);
   }

   public static void trace(String message, Throwable throwable) {
      $root.logger.trace(message, throwable);
   }

   public static void trace(Marker marker, String message) {
      $root.logger.trace(marker, message);
   }

   public static void trace(Marker marker, String format, Object argument) {
      $root.logger.trace(marker, format, argument);
   }

   public static void trace(Marker marker, String format, Object firstArgument, Object secondArgument) {
      $root.logger.trace(marker, format, firstArgument, secondArgument);
   }

   public static void trace(Marker marker, String format, Object... arguments) {
      $root.logger.trace(marker, format, arguments);
   }

   public static void trace(Marker marker, String message, Throwable throwable) {
      $root.logger.trace(marker, message, throwable);
   }

   public static void debug(LogVault vault, String message) {
      if ($root.logger.isDebugEnabled()) {
         $root.logger.debug(message);
      } else {
         vault.logger.debug(message);
      }

   }

   public static void debug(LogVault vault, String format, Object argument) {
      if ($root.logger.isDebugEnabled()) {
         $root.logger.debug(format, argument);
      } else {
         vault.logger.debug(format, argument);
      }

   }

   public static void debug(LogVault vault, String format, Object firstArgument, Object secondArgument) {
      if ($root.logger.isDebugEnabled()) {
         $root.logger.debug(format, firstArgument, secondArgument);
      } else {
         vault.logger.debug(format, firstArgument, secondArgument);
      }

   }

   public static void debug(LogVault vault, String format, Object... arguments) {
      if ($root.logger.isDebugEnabled()) {
         $root.logger.debug(format, arguments);
      } else {
         vault.logger.debug(format, arguments);
      }

   }

   public static void debug(LogVault vault, String message, Throwable throwable) {
      if ($root.logger.isDebugEnabled()) {
         $root.logger.debug(message, throwable);
      } else {
         vault.logger.debug(message, throwable);
      }

   }

   public static void debug(LogVault vault, Marker marker, String message) {
      if ($root.logger.isDebugEnabled()) {
         $root.logger.debug(marker, message);
      } else {
         vault.logger.debug(marker, message);
      }

   }

   public static void debug(LogVault vault, Marker marker, String format, Object argument) {
      if ($root.logger.isDebugEnabled()) {
         $root.logger.debug(marker, format, argument);
      } else {
         vault.logger.debug(marker, format, argument);
      }

   }

   public static void debug(LogVault vault, Marker marker, String format, Object firstArgument, Object secondArgument) {
      if ($root.logger.isDebugEnabled()) {
         $root.logger.debug(marker, format, firstArgument, secondArgument);
      } else {
         vault.logger.debug(marker, format, firstArgument, secondArgument);
      }

   }

   public static void debug(LogVault vault, Marker marker, String format, Object... arguments) {
      if ($root.logger.isDebugEnabled()) {
         $root.logger.debug(marker, format, arguments);
      } else {
         vault.logger.debug(marker, format, arguments);
      }

   }

   public static void debug(LogVault vault, Marker marker, String message, Throwable throwable) {
      if ($root.logger.isDebugEnabled()) {
         $root.logger.debug(marker, message, throwable);
      } else {
         vault.logger.debug(marker, message, throwable);
      }

   }

   public static void debug(String message) {
      $root.logger.debug(message);
   }

   public static void debug(String format, Object argument) {
      $root.logger.debug(format, argument);
   }

   public static void debug(String format, Object firstArgument, Object secondArgument) {
      $root.logger.debug(format, firstArgument, secondArgument);
   }

   public static void debug(String format, Object... arguments) {
      $root.logger.debug(format, arguments);
   }

   public static void debug(String message, Throwable throwable) {
      $root.logger.debug(message, throwable);
   }

   public static void debug(Marker marker, String message) {
      $root.logger.debug(marker, message);
   }

   public static void debug(Marker marker, String format, Object argument) {
      $root.logger.debug(marker, format, argument);
   }

   public static void debug(Marker marker, String format, Object firstArgument, Object secondArgument) {
      $root.logger.debug(marker, format, firstArgument, secondArgument);
   }

   public static void debug(Marker marker, String format, Object... arguments) {
      $root.logger.debug(marker, format, arguments);
   }

   public static void debug(Marker marker, String message, Throwable throwable) {
      $root.logger.debug(marker, message, throwable);
   }

   public static void info(LogVault vault, String message) {
      if ($root.logger.isInfoEnabled()) {
         $root.logger.info(message);
      } else {
         vault.logger.info(message);
      }

   }

   public static void info(LogVault vault, String format, Object argument) {
      if ($root.logger.isInfoEnabled()) {
         $root.logger.info(format, argument);
      } else {
         vault.logger.info(format, argument);
      }

   }

   public static void info(LogVault vault, String format, Object firstArgument, Object secondArgument) {
      if ($root.logger.isInfoEnabled()) {
         $root.logger.info(format, firstArgument, secondArgument);
      } else {
         vault.logger.info(format, firstArgument, secondArgument);
      }

   }

   public static void info(LogVault vault, String format, Object... arguments) {
      if ($root.logger.isInfoEnabled()) {
         $root.logger.info(format, arguments);
      } else {
         vault.logger.info(format, arguments);
      }

   }

   public static void info(LogVault vault, String message, Throwable throwable) {
      if ($root.logger.isInfoEnabled()) {
         $root.logger.info(message, throwable);
      } else {
         vault.logger.info(message, throwable);
      }

   }

   public static void info(LogVault vault, Marker marker, String message) {
      if ($root.logger.isInfoEnabled()) {
         $root.logger.info(marker, message);
      } else {
         vault.logger.info(marker, message);
      }

   }

   public static void info(LogVault vault, Marker marker, String format, Object argument) {
      if ($root.logger.isInfoEnabled()) {
         $root.logger.info(marker, format, argument);
      } else {
         vault.logger.info(marker, format, argument);
      }

   }

   public static void info(LogVault vault, Marker marker, String format, Object firstArgument, Object secondArgument) {
      if ($root.logger.isInfoEnabled()) {
         $root.logger.info(marker, format, firstArgument, secondArgument);
      } else {
         vault.logger.info(marker, format, firstArgument, secondArgument);
      }

   }

   public static void info(LogVault vault, Marker marker, String format, Object... arguments) {
      if ($root.logger.isInfoEnabled()) {
         $root.logger.info(marker, format, arguments);
      } else {
         vault.logger.info(marker, format, arguments);
      }

   }

   public static void info(LogVault vault, Marker marker, String message, Throwable throwable) {
      if ($root.logger.isInfoEnabled()) {
         $root.logger.info(marker, message, throwable);
      } else {
         vault.logger.info(marker, message, throwable);
      }

   }

   public static void info(String message) {
      $root.logger.info(message);
   }

   public static void info(String format, Object argument) {
      $root.logger.info(format, argument);
   }

   public static void info(String format, Object firstArgument, Object secondArgument) {
      $root.logger.info(format, firstArgument, secondArgument);
   }

   public static void info(String format, Object... arguments) {
      $root.logger.info(format, arguments);
   }

   public static void info(String message, Throwable throwable) {
      $root.logger.info(message, throwable);
   }

   public static void info(Marker marker, String message) {
      $root.logger.info(marker, message);
   }

   public static void info(Marker marker, String format, Object argument) {
      $root.logger.info(marker, format, argument);
   }

   public static void info(Marker marker, String format, Object firstArgument, Object secondArgument) {
      $root.logger.info(marker, format, firstArgument, secondArgument);
   }

   public static void info(Marker marker, String format, Object... arguments) {
      $root.logger.info(marker, format, arguments);
   }

   public static void info(Marker marker, String message, Throwable throwable) {
      $root.logger.info(marker, message, throwable);
   }

   public static void warn(LogVault vault, String message) {
      if ($root.logger.isWarnEnabled()) {
         $root.logger.warn(message);
      } else {
         vault.logger.warn(message);
      }

   }

   public static void warn(LogVault vault, String format, Object argument) {
      if ($root.logger.isWarnEnabled()) {
         $root.logger.warn(format, argument);
      } else {
         vault.logger.warn(format, argument);
      }

   }

   public static void warn(LogVault vault, String format, Object firstArgument, Object secondArgument) {
      if ($root.logger.isWarnEnabled()) {
         $root.logger.warn(format, firstArgument, secondArgument);
      } else {
         vault.logger.warn(format, firstArgument, secondArgument);
      }

   }

   public static void warn(LogVault vault, String format, Object... arguments) {
      if ($root.logger.isWarnEnabled()) {
         $root.logger.warn(format, arguments);
      } else {
         vault.logger.warn(format, arguments);
      }

   }

   public static void warn(LogVault vault, String message, Throwable throwable) {
      if ($root.logger.isWarnEnabled()) {
         $root.logger.warn(message, throwable);
      } else {
         vault.logger.warn(message, throwable);
      }

   }

   public static void warn(LogVault vault, Marker marker, String message) {
      if ($root.logger.isWarnEnabled()) {
         $root.logger.warn(marker, message);
      } else {
         vault.logger.warn(marker, message);
      }

   }

   public static void warn(LogVault vault, Marker marker, String format, Object argument) {
      if ($root.logger.isWarnEnabled()) {
         $root.logger.warn(marker, format, argument);
      } else {
         vault.logger.warn(marker, format, argument);
      }

   }

   public static void warn(LogVault vault, Marker marker, String format, Object firstArgument, Object secondArgument) {
      if ($root.logger.isWarnEnabled()) {
         $root.logger.warn(marker, format, firstArgument, secondArgument);
      } else {
         vault.logger.warn(marker, format, firstArgument, secondArgument);
      }

   }

   public static void warn(LogVault vault, Marker marker, String format, Object... arguments) {
      if ($root.logger.isWarnEnabled()) {
         $root.logger.warn(marker, format, arguments);
      } else {
         vault.logger.warn(marker, format, arguments);
      }

   }

   public static void warn(LogVault vault, Marker marker, String message, Throwable throwable) {
      if ($root.logger.isWarnEnabled()) {
         $root.logger.warn(marker, message, throwable);
      } else {
         vault.logger.warn(marker, message, throwable);
      }

   }

   public static void warn(String message) {
      $root.logger.warn(message);
   }

   public static void warn(String format, Object argument) {
      $root.logger.warn(format, argument);
   }

   public static void warn(String format, Object firstArgument, Object secondArgument) {
      $root.logger.warn(format, firstArgument, secondArgument);
   }

   public static void warn(String format, Object... arguments) {
      $root.logger.warn(format, arguments);
   }

   public static void warn(String message, Throwable throwable) {
      $root.logger.warn(message, throwable);
   }

   public static void warn(Marker marker, String message) {
      $root.logger.warn(marker, message);
   }

   public static void warn(Marker marker, String format, Object argument) {
      $root.logger.warn(marker, format, argument);
   }

   public static void warn(Marker marker, String format, Object firstArgument, Object secondArgument) {
      $root.logger.warn(marker, format, firstArgument, secondArgument);
   }

   public static void warn(Marker marker, String format, Object... arguments) {
      $root.logger.warn(marker, format, arguments);
   }

   public static void warn(Marker marker, String message, Throwable throwable) {
      $root.logger.warn(marker, message, throwable);
   }

   public static void error(LogVault vault, String message) {
      if ($root.logger.isErrorEnabled()) {
         $root.logger.error(message);
      } else {
         vault.logger.error(message);
      }

   }

   public static void error(LogVault vault, String format, Object argument) {
      if ($root.logger.isErrorEnabled()) {
         $root.logger.error(format, argument);
      } else {
         vault.logger.error(format, argument);
      }

   }

   public static void error(LogVault vault, String format, Object firstArgument, Object secondArgument) {
      if ($root.logger.isErrorEnabled()) {
         $root.logger.error(format, firstArgument, secondArgument);
      } else {
         vault.logger.error(format, firstArgument, secondArgument);
      }

   }

   public static void error(LogVault vault, String format, Object... arguments) {
      if ($root.logger.isErrorEnabled()) {
         $root.logger.error(format, arguments);
      } else {
         vault.logger.error(format, arguments);
      }

   }

   public static void error(LogVault vault, String message, Throwable throwable) {
      if ($root.logger.isErrorEnabled()) {
         $root.logger.error(message, throwable);
      } else {
         vault.logger.error(message, throwable);
      }

   }

   public static void error(LogVault vault, Marker marker, String message) {
      if ($root.logger.isErrorEnabled()) {
         $root.logger.error(marker, message);
      } else {
         vault.logger.error(marker, message);
      }

   }

   public static void error(LogVault vault, Marker marker, String format, Object argument) {
      if ($root.logger.isErrorEnabled()) {
         $root.logger.error(marker, format, argument);
      } else {
         vault.logger.error(marker, format, argument);
      }

   }

   public static void error(LogVault vault, Marker marker, String format, Object firstArgument, Object secondArgument) {
      if ($root.logger.isErrorEnabled()) {
         $root.logger.error(marker, format, firstArgument, secondArgument);
      } else {
         vault.logger.error(marker, format, firstArgument, secondArgument);
      }

   }

   public static void error(LogVault vault, Marker marker, String format, Object... arguments) {
      if ($root.logger.isErrorEnabled()) {
         $root.logger.error(marker, format, arguments);
      } else {
         vault.logger.error(marker, format, arguments);
      }

   }

   public static void error(LogVault vault, Marker marker, String message, Throwable throwable) {
      if ($root.logger.isErrorEnabled()) {
         $root.logger.error(marker, message, throwable);
      } else {
         vault.logger.error(marker, message, throwable);
      }

   }

   public static void error(String message) {
      $root.logger.error(message);
   }

   public static void error(String format, Object argument) {
      $root.logger.error(format, argument);
   }

   public static void error(String format, Object firstArgument, Object secondArgument) {
      $root.logger.error(format, firstArgument, secondArgument);
   }

   public static void error(String format, Object... arguments) {
      $root.logger.error(format, arguments);
   }

   public static void error(String message, Throwable throwable) {
      $root.logger.error(message, throwable);
   }

   public static void error(Marker marker, String message) {
      $root.logger.error(marker, message);
   }

   public static void error(Marker marker, String format, Object argument) {
      $root.logger.error(marker, format, argument);
   }

   public static void error(Marker marker, String format, Object firstArgument, Object secondArgument) {
      $root.logger.error(marker, format, firstArgument, secondArgument);
   }

   public static void error(Marker marker, String format, Object... arguments) {
      $root.logger.error(marker, format, arguments);
   }

   public static void error(Marker marker, String message, Throwable throwable) {
      $root.logger.error(marker, message, throwable);
   }

   public static boolean isTraceEnabled() {
      return $root.logger.isTraceEnabled();
   }

   public static boolean isTraceEnabled(Marker marker) {
      return $root.logger.isTraceEnabled(marker);
   }

   public static boolean isDebugEnabled() {
      return $root.logger.isDebugEnabled();
   }

   public static boolean isDebugEnabled(Marker marker) {
      return $root.logger.isDebugEnabled(marker);
   }

   public static boolean isInfoEnabled() {
      return $root.logger.isInfoEnabled();
   }

   public static boolean isInfoEnabled(Marker marker) {
      return $root.logger.isInfoEnabled(marker);
   }

   public static boolean isWarnEnabled() {
      return $root.logger.isWarnEnabled();
   }

   public static boolean isWarnEnabled(Marker marker) {
      return $root.logger.isWarnEnabled(marker);
   }

   public static boolean isErrorEnabled() {
      return $root.logger.isErrorEnabled();
   }

   public static boolean isErrorEnabled(Marker marker) {
      return $root.logger.isErrorEnabled(marker);
   }

   public static boolean isTraceEnabled(LogVault vault) {
      return isTraceEnabled() || vault.logger.isTraceEnabled();
   }

   public static boolean isTraceEnabled(LogVault vault, Marker marker) {
      return isTraceEnabled(marker) || vault.logger.isTraceEnabled(marker);
   }

   public static boolean isDebugEnabled(LogVault vault) {
      return isDebugEnabled() || vault.logger.isDebugEnabled();
   }

   public static boolean isDebugEnabled(LogVault vault, Marker marker) {
      return isDebugEnabled(marker) || vault.logger.isDebugEnabled(marker);
   }

   public static boolean isInfoEnabled(LogVault vault) {
      return isInfoEnabled() || vault.logger.isInfoEnabled();
   }

   public static boolean isInfoEnabled(LogVault vault, Marker marker) {
      return isInfoEnabled(marker) || vault.logger.isInfoEnabled(marker);
   }

   public static boolean isWarnEnabled(LogVault vault) {
      return isWarnEnabled() || vault.logger.isWarnEnabled();
   }

   public static boolean isWarnEnabled(LogVault vault, Marker marker) {
      return isWarnEnabled(marker) || vault.logger.isWarnEnabled(marker);
   }

   public static boolean isErrorEnabled(LogVault vault) {
      return isErrorEnabled() || vault.logger.isErrorEnabled();
   }

   public static boolean isErrorEnabled(LogVault vault, Marker marker) {
      return isErrorEnabled(marker) || vault.logger.isErrorEnabled(marker);
   }

   // $FF: synthetic method
   private static LogVault[] $values() {
      return new LogVault[]{$root, $archivedredolog, $connection, $ddlparser, $dictionary, $dmlparser, $driver, $eviction, $fetch, $logminer, $offset, $onlineredolog, $onlineredologfile, $oracle, $redolog, $resilience, $rows, $standby, $statement, $transaction, $window};
   }
}
