package co.appointment.shared.service.grcp;

import co.appointment.grpc.Address;
import co.appointment.grpc.BranchServiceGrpc;
import co.appointment.grpc.GetAllBranchesResponse;
import co.appointment.grpc.GetBranchByIdRequest;
import co.appointment.grpc.GetBranchResponse;
import co.appointment.shared.record.BranchSummary;
import com.google.protobuf.Empty;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public abstract class AbstractGrpcBranchClient implements GrpcBranchClient {

    private final BranchServiceGrpc.BranchServiceBlockingStub branchServiceBlockingStub;

    @Override
    public BranchSummary getBranchById(final UUID id) {
        GetBranchByIdRequest request =
                GetBranchByIdRequest.newBuilder().setId(id.toString()).build();
        try {
            GetBranchResponse response = branchServiceBlockingStub.processBranchById(request);
            if (response == null) {
                return null;
            }
            if (log.isTraceEnabled()) {
                log.trace("GetBranchResponse=[{}]", response);
            }
            return mapFromGetBranchResponse(response);
        } catch (Exception exception) {
            log.error(exception.getMessage(), exception);
            return null;
        }
    }

    @Override
    public List<BranchSummary> getAllBranches() {
        GetAllBranchesResponse response =
                branchServiceBlockingStub.processAllBranches(Empty.newBuilder().build());
        if (response == null || response.getBranchesCount() == 0) {
            return Collections.emptyList();
        }
        return response.getBranchesList().stream()
                .map(this::mapFromGetBranchResponse)
                .toList();
    }

    private BranchSummary mapFromGetBranchResponse(final GetBranchResponse response) {
        Address physicalAddress = response.getPhysicalAddress();
        return new BranchSummary(
                UUID.fromString(response.getId()),
                response.getName(),
                physicalAddress.getAddressLine1(),
                physicalAddress.getAddressLine2(),
                physicalAddress.getSuburb(),
                physicalAddress.getCity(),
                physicalAddress.getProvince(),
                physicalAddress.getPostalCode(),
                response.getEmailAddress(),
                response.getLandLine(),
                response.getFaxNumber());
    }
}
