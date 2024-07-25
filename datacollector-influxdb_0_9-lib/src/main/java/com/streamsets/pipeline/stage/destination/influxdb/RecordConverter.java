package com.streamsets.pipeline.stage.destination.influxdb;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import java.util.List;

public interface RecordConverter {
   List getPoints(Record var1) throws OnRecordErrorException;
}
