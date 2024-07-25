package com.streamsets.pipeline.stage.webclient.common.description.contract;

import com.streamsets.pipeline.stage.webclient.common.domain.PaginationModeValues;
import java.util.List;

public interface WebClientResponseConfiguration {
   List statusActions();

   List timeoutActions();

   String errorField();

   PaginationModeValues paginationMode();

   String nextPageLinkBase();

   String nextPageLinkFieldPath();

   String nextPageLinkHeader();

   String stopCondition();

   long startAtOffset();

   long stopAtOffset();

   long startAtPage();

   long stopAtPage();

   String resultFieldPath();

   boolean keepAllFields();
}
