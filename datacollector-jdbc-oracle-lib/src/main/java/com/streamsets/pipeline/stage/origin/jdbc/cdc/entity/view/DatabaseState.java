package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view;

import java.math.BigDecimal;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class DatabaseState {
   private String catalog;
   private BigDecimal incarnation;
   private BigDecimal systemChangeNumber;
   private String databaseTimeZone;
   private String sessionTimeZone;
   private String systemDate;
   private String systemTimestamp;
   private String currentDate;
   private String localTimestamp;
   private String currentTimestamp;
   private String language;
   private String territory;
   private String sort;
   private String numericCharacters;
   private String calendar;
   private String dateLanguage;
   private String dateFormat;
   private String timeFormat;
   private String timestampFormat;
   private String timeZonedFormat;
   private String timestampZonedFormat;
   private String comparison;
   private String lengthSemantics;
   private String ncharConversionException;
   private String currency;
   private String isoCurrency;
   private String dualCurrency;
   private String characterSet;
   private String nationalCharacterSet;

   public String getCatalog() {
      return this.catalog;
   }

   public void setCatalog(String catalog) {
      this.catalog = catalog;
   }

   public BigDecimal getIncarnation() {
      return this.incarnation;
   }

   public void setIncarnation(BigDecimal incarnation) {
      this.incarnation = incarnation;
   }

   public BigDecimal getSystemChangeNumber() {
      return this.systemChangeNumber;
   }

   public void setSystemChangeNumber(BigDecimal systemChangeNumber) {
      this.systemChangeNumber = systemChangeNumber;
   }

   public String getDatabaseTimeZone() {
      return this.databaseTimeZone;
   }

   public void setDatabaseTimeZone(String databaseTimeZone) {
      this.databaseTimeZone = databaseTimeZone;
   }

   public String getSessionTimeZone() {
      return this.sessionTimeZone;
   }

   public void setSessionTimeZone(String sessionTimeZone) {
      this.sessionTimeZone = sessionTimeZone;
   }

   public String getSystemDate() {
      return this.systemDate;
   }

   public void setSystemDate(String systemDate) {
      this.systemDate = systemDate;
   }

   public String getSystemTimestamp() {
      return this.systemTimestamp;
   }

   public void setSystemTimestamp(String systemTimestamp) {
      this.systemTimestamp = systemTimestamp;
   }

   public String getCurrentDate() {
      return this.currentDate;
   }

   public void setCurrentDate(String currentDate) {
      this.currentDate = currentDate;
   }

   public String getLocalTimestamp() {
      return this.localTimestamp;
   }

   public void setLocalTimestamp(String localTimestamp) {
      this.localTimestamp = localTimestamp;
   }

   public String getCurrentTimestamp() {
      return this.currentTimestamp;
   }

   public void setCurrentTimestamp(String currentTimestamp) {
      this.currentTimestamp = currentTimestamp;
   }

   public String getLanguage() {
      return this.language;
   }

   public void setLanguage(String language) {
      this.language = language;
   }

   public String getTerritory() {
      return this.territory;
   }

   public void setTerritory(String territory) {
      this.territory = territory;
   }

   public String getSort() {
      return this.sort;
   }

   public void setSort(String sort) {
      this.sort = sort;
   }

   public String getNumericCharacters() {
      return this.numericCharacters;
   }

   public void setNumericCharacters(String numericCharacters) {
      this.numericCharacters = numericCharacters;
   }

   public String getCalendar() {
      return this.calendar;
   }

   public void setCalendar(String calendar) {
      this.calendar = calendar;
   }

   public String getDateLanguage() {
      return this.dateLanguage;
   }

   public void setDateLanguage(String dateLanguage) {
      this.dateLanguage = dateLanguage;
   }

   public String getDateFormat() {
      return this.dateFormat;
   }

   public void setDateFormat(String dateFormat) {
      this.dateFormat = dateFormat;
   }

   public String getTimeFormat() {
      return this.timeFormat;
   }

   public void setTimeFormat(String timeFormat) {
      this.timeFormat = timeFormat;
   }

   public String getTimestampFormat() {
      return this.timestampFormat;
   }

   public void setTimestampFormat(String timestampFormat) {
      this.timestampFormat = timestampFormat;
   }

   public String getTimeZonedFormat() {
      return this.timeZonedFormat;
   }

   public void setTimeZonedFormat(String timeZonedFormat) {
      this.timeZonedFormat = timeZonedFormat;
   }

   public String getTimestampZonedFormat() {
      return this.timestampZonedFormat;
   }

   public void setTimestampZonedFormat(String timestampZonedFormat) {
      this.timestampZonedFormat = timestampZonedFormat;
   }

   public String getComparison() {
      return this.comparison;
   }

   public void setComparison(String comparison) {
      this.comparison = comparison;
   }

   public String getLengthSemantics() {
      return this.lengthSemantics;
   }

   public void setLengthSemantics(String lengthSemantics) {
      this.lengthSemantics = lengthSemantics;
   }

   public String getNcharConversionException() {
      return this.ncharConversionException;
   }

   public void setNcharConversionException(String ncharConversionException) {
      this.ncharConversionException = ncharConversionException;
   }

   public String getCurrency() {
      return this.currency;
   }

   public void setCurrency(String currency) {
      this.currency = currency;
   }

   public String getIsoCurrency() {
      return this.isoCurrency;
   }

   public void setIsoCurrency(String isoCurrency) {
      this.isoCurrency = isoCurrency;
   }

   public String getDualCurrency() {
      return this.dualCurrency;
   }

   public void setDualCurrency(String dualCurrency) {
      this.dualCurrency = dualCurrency;
   }

   public String getCharacterSet() {
      return this.characterSet;
   }

   public void setCharacterSet(String characterSet) {
      this.characterSet = characterSet;
   }

   public String getNationalCharacterSet() {
      return this.nationalCharacterSet;
   }

   public void setNationalCharacterSet(String nationalCharacterSet) {
      this.nationalCharacterSet = nationalCharacterSet;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)).append("catalog", this.catalog).append("incarnation", this.incarnation).append("systemChangeNumber", this.systemChangeNumber).append("databaseTimeZone", this.databaseTimeZone).append("sessionTimeZone", this.sessionTimeZone).append("systemDate", this.systemDate).append("systemTimestamp", this.systemTimestamp).append("currentDate", this.currentDate).append("localTimestamp", this.localTimestamp).append("currentTimestamp", this.currentTimestamp).append("language", this.language).append("territory", this.territory).append("sort", this.sort).append("numericCharacters", this.numericCharacters).append("calendar", this.calendar).append("dateLanguage", this.dateLanguage).append("dateFormat", this.dateFormat).append("timeFormat", this.timeFormat).append("timestampFormat", this.timestampFormat).append("timeZonedFormat", this.timeZonedFormat).append("timestampZonedFormat", this.timestampZonedFormat).append("comparison", this.comparison).append("lengthSemantics", this.lengthSemantics).append("ncharConversionException", this.ncharConversionException).append("currency", this.currency).append("isoCurrency", this.isoCurrency).append("dualCurrency", this.dualCurrency).append("characterSet", this.characterSet).append("nationalCharacterSet", this.nationalCharacterSet).toString();
   }
}
