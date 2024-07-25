package com.streamsets.datacollector.validation;

import org.apache.commons.validator.routines.UrlValidator;

public class SnowflakeURLValidator extends UrlValidator {
   public SnowflakeURLValidator(String[] schemes) {
      super(schemes);
   }

   protected boolean isValidAuthority(String authority) {
      return super.isValidAuthority(authority.replace('_', '-'));
   }
}
