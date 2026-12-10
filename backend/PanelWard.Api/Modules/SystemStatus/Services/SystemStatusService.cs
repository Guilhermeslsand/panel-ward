using PanelWard.Api.Modules.SystemStatus.Schemas;

namespace PanelWard.Api.Modules.SystemStatus.Services;

public sealed class SystemStatusService : ISystemStatusService
{
    public SystemStatusResponse GetStatus()
    {
        return new SystemStatusResponse(
            Application: "Panel Ward",
            Status: "running"
        );
    }
}