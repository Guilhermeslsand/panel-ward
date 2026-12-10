namespace PanelWard.Api.Modules.SystemStatus.Schemas;

//Sealed impedem que outros tipos herdem desse record
public sealed record SystemStatusResponse(
    string Application,
    string Status
);