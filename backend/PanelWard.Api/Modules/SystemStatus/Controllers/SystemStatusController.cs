using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Mvc;
using PanelWard.Api.Modules.SystemStatus.Schemas;
using PanelWard.Api.Modules.SystemStatus.Services;
namespace PanelWard.Api.Modules.SystemStatus.Controllers;

[ApiController]
[Route("api/system")]
public class SystemStatusController : ControllerBase
{
    private readonly ISystemStatusService _service;

    public SystemStatusController(
        ISystemStatusService service
    )
    {
        _service = service;
    }
    
    [HttpGet("status")]
    public ActionResult<SystemStatusResponse> GetStatus()
    {
        var response = _service.GetStatus();

        return Ok(response);
    }
}

