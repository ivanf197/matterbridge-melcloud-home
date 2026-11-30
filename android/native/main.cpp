#include <csignal>
#include <cstdlib>
#include <sys/prctl.h>
#include <unistd.h>

// The mobile SDK exports the same entry point as upstream Node.
namespace node { int Start(int argc, char** argv); }

int main(int argc, char** argv) {
    const char* parent = std::getenv("BRIDGE_SERVICE_PID");
    if (!parent || prctl(PR_SET_PDEATHSIG, SIGKILL) != 0 || getppid() != std::atoi(parent)) return 125;
    return node::Start(argc, argv);
}
