using PanelWard.Api.Modules.SystemStatus.Schemas;

namespace PanelWard.Api.Modules.SystemStatus.Services;

public interface ISystemStatusService
{
    SystemStatusResponse GetStatus();
}