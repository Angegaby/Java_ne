package NE.JAVA.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MeterReadingCaptureResponse {
    private MeterReadingResponse reading;
    private BillResponse bill;
}
