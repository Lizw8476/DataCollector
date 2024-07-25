package com.streamsets.datacollector.antennadoctor.engine.jexl;

import com.streamsets.pipeline.api.ErrorCode;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class StageIssueJexl {
   private final Throwable exception;
   private final String errorMessage;
   private final ErrorCode errorCode;
   private final List args;
   private final String groupName;
   private final String configName;

   public StageIssueJexl(Throwable e) {
      this.exception = e;
      this.errorMessage = e.getMessage();
      this.errorCode = null;
      this.args = Collections.emptyList();
      this.groupName = null;
      this.configName = null;
   }

   public StageIssueJexl(String errorMessage) {
      this.exception = null;
      this.errorMessage = errorMessage;
      this.errorCode = null;
      this.args = Collections.emptyList();
      this.groupName = null;
      this.configName = null;
   }

   public StageIssueJexl(ErrorCode errorCode, Object... args) {
      this.exception = null;
      this.errorMessage = null;
      this.errorCode = errorCode;
      this.args = Arrays.asList(args);
      this.groupName = null;
      this.configName = null;
   }

   public StageIssueJexl(String groupName, String configName, ErrorCode errorCode, Object... args) {
      this.exception = null;
      this.errorMessage = null;
      this.errorCode = errorCode;
      this.args = Arrays.asList(args);
      this.groupName = groupName;
      this.configName = configName;
   }

   public Throwable exception() {
      return this.exception;
   }

   public String errorMessage() {
      return this.errorMessage;
   }

   public ErrorCode errorCode() {
      return this.errorCode;
   }

   public List args() {
      return this.args;
   }

   public Object args(int i) {
      if (this.args == null) {
         return null;
      } else {
         return i >= this.args.size() ? null : this.args.get(i);
      }
   }

   public String groupName() {
      return this.groupName;
   }

   public String configName() {
      return this.configName;
   }
}
