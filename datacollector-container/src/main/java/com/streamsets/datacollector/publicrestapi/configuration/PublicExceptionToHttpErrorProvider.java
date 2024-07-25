package com.streamsets.datacollector.publicrestapi.configuration;

import com.streamsets.datacollector.restapi.configuration.ExceptionToHttpErrorProvider;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

@Provider
public class PublicExceptionToHttpErrorProvider extends ExceptionToHttpErrorProvider implements ExceptionMapper<Exception> {
}
