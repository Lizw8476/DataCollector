package com.streamsets.datacollector.security;

public class IllegalImpersonationException extends Exception {
   private final String requestedUser;
   private final String currentUser;

   public IllegalImpersonationException(String requestedUser, String currentUser) {
      super(String.format("User %s cannot impersonate %s", currentUser, requestedUser));
      this.requestedUser = requestedUser;
      this.currentUser = currentUser;
   }

   public String getRequestedUser() {
      return this.requestedUser;
   }

   public String getCurrentUser() {
      return this.currentUser;
   }
}
