package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.state;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion.DayLightSavingTimeHelper;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.DayLightSavingTimeHaltReason;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.DayLightSavingTimeAnalysis;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.DayLightSavingTimeGap;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.LocalDateTimeWindow;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.time.zone.ZoneOffsetTransition;
import java.time.zone.ZoneOffsetTransitionRule;
import java.time.zone.ZoneRules;
import java.time.zone.ZoneRulesException;
import java.time.zone.ZoneRulesProvider;
import java.util.Iterator;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DayLightSavingTimeAssistant {
   private static final Logger LOG = LoggerFactory.getLogger(DayLightSavingTimeAssistant.class);
   public static final String GMT = "GMT";
   public static final String ETC = "Etc";
   public static final String SLASH = "/";
   public static final Pattern OFFSET_PATTERN = Pattern.compile("^.*([+-])(\\d{1,2}):\\d{1,2}$");
   private final ZoneId zoneId;
   private final TimeZone timeZone;
   private final ZoneRules zoneRules;
   private final String rulesVersion;

   public DayLightSavingTimeAssistant(ZoneId zoneId) {
      this.zoneId = zoneId;
      this.timeZone = TimeZone.getTimeZone(this.zoneId);
      this.zoneRules = this.zoneId.getRules();

      String rulesVersion;
      try {
         rulesVersion = (String)ZoneRulesProvider.getVersions(this.zoneId.getId()).lastEntry().getKey();
      } catch (ZoneRulesException var8) {
         if (this.zoneId.getId().startsWith("GMT")) {
            try {
               Matcher matcher = OFFSET_PATTERN.matcher(this.zoneId.getId());
               if (matcher.matches()) {
                  String sign = matcher.group(1);
                  int offset = Integer.parseInt(matcher.group(2));
                  rulesVersion = (String)ZoneRulesProvider.getVersions("Etc/GMT" + sign + offset).lastEntry().getKey();
               } else {
                  rulesVersion = (String)ZoneRulesProvider.getVersions("GMT").lastEntry().getKey();
               }
            } catch (ZoneRulesException var7) {
               rulesVersion = (String)ZoneRulesProvider.getVersions("GMT").lastEntry().getKey();
            }
         } else {
            rulesVersion = (String)ZoneRulesProvider.getVersions("GMT").lastEntry().getKey();
         }
      }

      this.rulesVersion = rulesVersion;
      LOG.trace(String.format("Using DST assistant: %s", this));
   }

   public DayLightSavingTimeAnalysis checkCriticalZone(DayLightSavingTimeAnalysis dayLightSavingTimeAnalysis) {
      LOG.trace(String.format("Analyzing DST criticality for zone %s", this.getZoneId().toString()));
      dayLightSavingTimeAnalysis.setCriticalZone(!this.zoneRules.getTransitionRules().isEmpty());
      LOG.trace(String.format("Does time zone in use (%s) observe DST? %b", this.getZoneId().toString(), dayLightSavingTimeAnalysis.isCriticalZone()));
      return dayLightSavingTimeAnalysis;
   }

   public DayLightSavingTimeAnalysis checkCriticalZone() {
      return this.checkCriticalZone(new DayLightSavingTimeAnalysis());
   }

   public DayLightSavingTimeAnalysis checkCriticalInstant(DayLightSavingTimeAnalysis dayLightSavingTimeAnalysis, LocalDateTime instant) {
      if (LOG.isTraceEnabled()) {
         LOG.trace(String.format("Analyzing DST criticality for instant %s in zone %s", instant.toString(), this.getZoneId().toString()));
      }

      this.checkCriticalZone(dayLightSavingTimeAnalysis);
      if (dayLightSavingTimeAnalysis.isCriticalZone()) {
         this.checkOverlappingInstant(dayLightSavingTimeAnalysis, instant);
         if (dayLightSavingTimeAnalysis.isCriticalInstant()) {
            switch (dayLightSavingTimeAnalysis.getHaltReason()) {
               case MINING_PAST_DST:
                  dayLightSavingTimeAnalysis.setHaltTime(dayLightSavingTimeAnalysis.getLeftTimeGap().getTransition().getDuration().toMillis());
                  break;
               case MINING_FUTURE_DST:
                  dayLightSavingTimeAnalysis.setHaltTime(dayLightSavingTimeAnalysis.getRightTimeGap().getTransition().getDuration().toMillis());
            }

            dayLightSavingTimeAnalysis.setHaltTime(Math.abs(dayLightSavingTimeAnalysis.getHaltTime()));
            dayLightSavingTimeAnalysis.setHaltTime(dayLightSavingTimeAnalysis.getHaltTime() + 900000L + 60000L);
         }
      } else {
         dayLightSavingTimeAnalysis.setCriticalInstant(false);
         dayLightSavingTimeAnalysis.setActualTimeGap(null);
         dayLightSavingTimeAnalysis.setHaltReason(null);
         dayLightSavingTimeAnalysis.setHaltTime(0L);
      }

      if (LOG.isTraceEnabled()) {
         LOG.trace(String.format("Does instant %s overlap DST shifted gap in zone %s (%s :: %s)? %b :: %s # %s", DayLightSavingTimeHelper.timeFormat.format(instant), this.getZoneId().toString(), dayLightSavingTimeAnalysis.getLeftTimeGap() == null ? null : dayLightSavingTimeAnalysis.getLeftTimeGap().toString(), dayLightSavingTimeAnalysis.getRightTimeGap() == null ? null : dayLightSavingTimeAnalysis.getRightTimeGap().toString(), dayLightSavingTimeAnalysis.isCriticalInstant(), dayLightSavingTimeAnalysis.getHaltReason(), DayLightSavingTimeHelper.numericFormat.format(dayLightSavingTimeAnalysis.getHaltTime())));
      }

      return dayLightSavingTimeAnalysis;
   }

   public DayLightSavingTimeAnalysis checkCriticalInstant(LocalDateTime instant) {
      return this.checkCriticalInstant(new DayLightSavingTimeAnalysis(), instant);
   }

   public DayLightSavingTimeAnalysis checkCriticalWindow(DayLightSavingTimeAnalysis dayLightSavingTimeAnalysis, LocalDateTime start, LocalDateTime end) {
      LocalDateTimeWindow window;
      if (start.isBefore(end)) {
         window = new LocalDateTimeWindow(start, end);
      } else {
         window = new LocalDateTimeWindow(end, start);
      }

      if (LOG.isTraceEnabled()) {
         LOG.trace(String.format("Analyzing DST criticality for window %s in zone %s", window.toString(), this.getZoneId().toString()));
      }

      this.checkCriticalZone(dayLightSavingTimeAnalysis);
      if (dayLightSavingTimeAnalysis.isCriticalZone()) {
         this.checkOverlappingWindow(dayLightSavingTimeAnalysis, window);
         if (dayLightSavingTimeAnalysis.isCriticalWindow()) {
            LocalDateTime leftMost = dayLightSavingTimeAnalysis.getActualTimeWindow().getLeft().isAfter(start) ? start : dayLightSavingTimeAnalysis.getActualTimeWindow().getLeft();
            LocalDateTime rightMost = dayLightSavingTimeAnalysis.getActualTimeWindow().getRight().isBefore(end) ? end : dayLightSavingTimeAnalysis.getActualTimeWindow().getRight();
            leftMost = leftMost.minusSeconds(60L);
            rightMost = rightMost.plusSeconds(60L);
            dayLightSavingTimeAnalysis.setWrapperTimeWindow(new LocalDateTimeWindow(leftMost, rightMost));
            dayLightSavingTimeAnalysis.setHaltTime(ChronoUnit.MILLIS.between(dayLightSavingTimeAnalysis.getWrapperTimeWindow().getLeft(), dayLightSavingTimeAnalysis.getWrapperTimeWindow().getRight()));
            dayLightSavingTimeAnalysis.setHaltTime(Math.abs(dayLightSavingTimeAnalysis.getHaltTime()));
         } else {
            dayLightSavingTimeAnalysis.setCriticalWindow(false);
            dayLightSavingTimeAnalysis.setActualTimeWindow(null);
            dayLightSavingTimeAnalysis.setWrapperTimeWindow(null);
            dayLightSavingTimeAnalysis.setHaltReason(null);
            dayLightSavingTimeAnalysis.setHaltTime(0L);
         }
      }

      if (LOG.isTraceEnabled()) {
         LOG.trace(String.format("Does window %s overlap DST shifted gap in zone %s (%s :: %s)? %b :: %s # %s @ %s", window, this.getZoneId().toString(), dayLightSavingTimeAnalysis.getActualTimeWindow() == null ? null : DayLightSavingTimeHelper.timeFormat.format(dayLightSavingTimeAnalysis.getActualTimeWindow().getLeft()), dayLightSavingTimeAnalysis.getActualTimeWindow() == null ? null : DayLightSavingTimeHelper.timeFormat.format(dayLightSavingTimeAnalysis.getActualTimeWindow().getRight()), dayLightSavingTimeAnalysis.isCriticalWindow(), dayLightSavingTimeAnalysis.getHaltReason(), DayLightSavingTimeHelper.numericFormat.format(dayLightSavingTimeAnalysis.getHaltTime()), dayLightSavingTimeAnalysis.getWrapperTimeWindow()));
      }

      return dayLightSavingTimeAnalysis;
   }

   public DayLightSavingTimeAnalysis checkCriticalWindow(LocalDateTime start, LocalDateTime end) {
      return this.checkCriticalWindow(new DayLightSavingTimeAnalysis(), start, end);
   }

   private DayLightSavingTimeAnalysis checkOverlappingInstant(DayLightSavingTimeAnalysis dayLightSavingTimeAnalysis, LocalDateTime instant) {
      dayLightSavingTimeAnalysis.setLeftTimeGap(this.computeLeftDate(instant));
      dayLightSavingTimeAnalysis.setRightTimeGap(this.computeRightDate(instant));
      if (!instant.isEqual(dayLightSavingTimeAnalysis.getLeftTimeGap().getShiftedRange().getLeft()) && !instant.isAfter(dayLightSavingTimeAnalysis.getLeftTimeGap().getShiftedRange().getLeft()) || !instant.isEqual(dayLightSavingTimeAnalysis.getLeftTimeGap().getShiftedRange().getRight()) && !instant.isBefore(dayLightSavingTimeAnalysis.getLeftTimeGap().getShiftedRange().getRight())) {
         if ((instant.isEqual(dayLightSavingTimeAnalysis.getRightTimeGap().getShiftedRange().getLeft()) || instant.isAfter(dayLightSavingTimeAnalysis.getRightTimeGap().getShiftedRange().getLeft())) && (instant.isEqual(dayLightSavingTimeAnalysis.getRightTimeGap().getShiftedRange().getRight()) || instant.isBefore(dayLightSavingTimeAnalysis.getRightTimeGap().getShiftedRange().getRight()))) {
            dayLightSavingTimeAnalysis.setCriticalInstant(true);
            dayLightSavingTimeAnalysis.setHaltReason(DayLightSavingTimeHaltReason.MINING_FUTURE_DST);
            dayLightSavingTimeAnalysis.setActualTimeGap(dayLightSavingTimeAnalysis.getRightTimeGap());
         }
      } else {
         dayLightSavingTimeAnalysis.setCriticalInstant(true);
         dayLightSavingTimeAnalysis.setHaltReason(DayLightSavingTimeHaltReason.MINING_PAST_DST);
         dayLightSavingTimeAnalysis.setActualTimeGap(dayLightSavingTimeAnalysis.getLeftTimeGap());
      }

      return dayLightSavingTimeAnalysis;
   }

   private DayLightSavingTimeAnalysis checkOverlappingWindow(DayLightSavingTimeAnalysis dayLightSavingTimeAnalysis, LocalDateTimeWindow window) {
      DayLightSavingTimeAnalysis startDayLightSavingTimeAnalysis = new DayLightSavingTimeAnalysis();
      startDayLightSavingTimeAnalysis.setCriticalZone(dayLightSavingTimeAnalysis.isCriticalZone());
      this.checkOverlappingInstant(startDayLightSavingTimeAnalysis, window.getLeft());
      if ((window.getLeft().isEqual(startDayLightSavingTimeAnalysis.getLeftTimeGap().getShiftedRange().getLeft()) || window.getLeft().isAfter(startDayLightSavingTimeAnalysis.getLeftTimeGap().getShiftedRange().getLeft())) && (window.getLeft().isEqual(startDayLightSavingTimeAnalysis.getLeftTimeGap().getShiftedRange().getRight()) || window.getLeft().isBefore(startDayLightSavingTimeAnalysis.getLeftTimeGap().getShiftedRange().getRight()))) {
         startDayLightSavingTimeAnalysis.setCriticalInstant(true);
         startDayLightSavingTimeAnalysis.setHaltReason(DayLightSavingTimeHaltReason.MINING_PAST_DST);
         startDayLightSavingTimeAnalysis.setActualTimeGap(startDayLightSavingTimeAnalysis.getLeftTimeGap());
      } else if (!window.getLeft().isEqual(startDayLightSavingTimeAnalysis.getRightTimeGap().getShiftedRange().getLeft()) && !window.getLeft().isAfter(startDayLightSavingTimeAnalysis.getRightTimeGap().getShiftedRange().getLeft()) || !window.getLeft().isEqual(startDayLightSavingTimeAnalysis.getRightTimeGap().getShiftedRange().getRight()) && !window.getLeft().isBefore(startDayLightSavingTimeAnalysis.getRightTimeGap().getShiftedRange().getRight())) {
         startDayLightSavingTimeAnalysis.setCriticalInstant(false);
         startDayLightSavingTimeAnalysis.setHaltReason(null);
         startDayLightSavingTimeAnalysis.setActualTimeGap(startDayLightSavingTimeAnalysis.getRightTimeGap());
      } else {
         startDayLightSavingTimeAnalysis.setCriticalInstant(true);
         startDayLightSavingTimeAnalysis.setHaltReason(DayLightSavingTimeHaltReason.MINING_FUTURE_DST);
         startDayLightSavingTimeAnalysis.setActualTimeGap(startDayLightSavingTimeAnalysis.getRightTimeGap());
      }

      DayLightSavingTimeAnalysis endDayLightSavingTimeAnalysis = new DayLightSavingTimeAnalysis();
      endDayLightSavingTimeAnalysis.setCriticalZone(dayLightSavingTimeAnalysis.isCriticalZone());
      this.checkOverlappingInstant(endDayLightSavingTimeAnalysis, window.getRight());
      if (!window.getRight().isEqual(endDayLightSavingTimeAnalysis.getLeftTimeGap().getShiftedRange().getLeft()) && !window.getRight().isAfter(endDayLightSavingTimeAnalysis.getLeftTimeGap().getShiftedRange().getLeft()) || !window.getRight().isEqual(endDayLightSavingTimeAnalysis.getLeftTimeGap().getShiftedRange().getRight()) && !window.getRight().isBefore(endDayLightSavingTimeAnalysis.getLeftTimeGap().getShiftedRange().getRight())) {
         if (!window.getRight().isEqual(endDayLightSavingTimeAnalysis.getRightTimeGap().getShiftedRange().getLeft()) && !window.getRight().isAfter(endDayLightSavingTimeAnalysis.getRightTimeGap().getShiftedRange().getLeft()) || !window.getRight().isEqual(endDayLightSavingTimeAnalysis.getRightTimeGap().getShiftedRange().getRight()) && !window.getRight().isBefore(endDayLightSavingTimeAnalysis.getRightTimeGap().getShiftedRange().getRight())) {
            endDayLightSavingTimeAnalysis.setCriticalInstant(false);
            endDayLightSavingTimeAnalysis.setHaltReason(null);
            endDayLightSavingTimeAnalysis.setActualTimeGap(endDayLightSavingTimeAnalysis.getLeftTimeGap());
         } else {
            endDayLightSavingTimeAnalysis.setCriticalInstant(true);
            endDayLightSavingTimeAnalysis.setHaltReason(DayLightSavingTimeHaltReason.MINING_FUTURE_DST);
            endDayLightSavingTimeAnalysis.setActualTimeGap(endDayLightSavingTimeAnalysis.getRightTimeGap());
         }
      } else {
         endDayLightSavingTimeAnalysis.setCriticalInstant(true);
         endDayLightSavingTimeAnalysis.setHaltReason(DayLightSavingTimeHaltReason.MINING_PAST_DST);
         endDayLightSavingTimeAnalysis.setActualTimeGap(endDayLightSavingTimeAnalysis.getLeftTimeGap());
      }

      LocalDateTimeWindow gapsWindow = new LocalDateTimeWindow(startDayLightSavingTimeAnalysis.getActualTimeGap().getShiftedRange().getLeft(), endDayLightSavingTimeAnalysis.getActualTimeGap().getShiftedRange().getRight());
      if (window.overlaps(gapsWindow)) {
         dayLightSavingTimeAnalysis.setCriticalWindow(true);
         dayLightSavingTimeAnalysis.setHaltReason(DayLightSavingTimeHaltReason.MINING_WINDOW_DST);
         dayLightSavingTimeAnalysis.setActualTimeWindow(gapsWindow);
      }

      return dayLightSavingTimeAnalysis;
   }

   private DayLightSavingTimeGap computeLeftDate(LocalDateTime instant) {
      ZoneOffsetTransition transition = this.computeTransition(instant);
      if (transition == null) {
         transition = this.getZoneRules().previousTransition(ZonedDateTime.of(instant, this.getZoneId()).toInstant());
      }

      return new DayLightSavingTimeGap(transition);
   }

   private DayLightSavingTimeGap computeRightDate(LocalDateTime instant) {
      ZoneOffsetTransition transition = this.computeTransition(instant);
      if (transition == null) {
         transition = this.getZoneRules().nextTransition(ZonedDateTime.of(instant, this.getZoneId()).toInstant());
      }

      return new DayLightSavingTimeGap(transition);
   }

   private ZoneOffsetTransition computeTransition(LocalDateTime instant) {
      ZoneOffsetTransition transition = this.getZoneRules().getTransition(instant);
      if (transition == null) {
         transition = this.getZoneRules().getTransition(instant.minusSeconds(1L));
         ZoneOffsetTransition previousTransition = this.getZoneRules().previousTransition(ZonedDateTime.of(instant, this.getZoneId()).toInstant());
         ZoneOffsetTransition nextTransition = this.getZoneRules().nextTransition(ZonedDateTime.of(instant, this.getZoneId()).toInstant());
         if (transition != null && previousTransition != null && nextTransition != null && transition.compareTo(previousTransition) <= 0 && transition.compareTo(nextTransition) >= 0) {
            transition = null;
         }
      }

      return transition;
   }

   public ZoneId getZoneId() {
      return this.zoneId;
   }

   public TimeZone getTimeZone() {
      return this.timeZone;
   }

   public ZoneRules getZoneRules() {
      return this.zoneRules;
   }

   public String getRulesVersion() {
      return this.rulesVersion;
   }

   public String toString() {
      StringBuilder stringBuilder = new StringBuilder();
      stringBuilder.append("zoneId").append('=').append('\'').append(this.getZoneId().toString()).append('\'').append(',').append("timeZone").append('=').append('\'').append(this.getTimeZone().toString()).append('\'').append(',').append("zoneRules").append('=').append('\'').append(this.zoneRules.toString()).append('\'').append(',');
      Iterator var2 = this.zoneRules.getTransitionRules().iterator();

      while(var2.hasNext()) {
         ZoneOffsetTransitionRule zoneOffsetTransitionRule = (ZoneOffsetTransitionRule)var2.next();
         stringBuilder.append("transitionRule").append('=').append('\'').append(zoneOffsetTransitionRule.toString()).append('\'').append(',');
      }

      stringBuilder.append("rulesVersion").append('=').append('\'').append(this.getRulesVersion()).append('\'');
      return stringBuilder.toString();
   }
}
