# Jarvis Mobile project agent

Python 3.12 and httpx. Requires the custom Jarvis Mobile v4 server, not the upstream OpenUltron server. Run test_agent.py before deployment. Back up server.py. With the server stopped, run python install.py PATH_TO_MOBILE and restart the manager. The launcher must put the Mobile directory on sys.path. Use only a personal, authenticated instance. All paired clients share a single workspace.

Use the authenticated ask endpoint. Type "Помощ проекти" for commands. "Създай проект: функция за сбор на числа" starts one job. "Моите проекти" lists recent jobs. "Статус ABC123" and "Покажи код ABC123" take a returned ID. "Подобри ABC123: добави проверка" creates a separate version with the previous source as context (first 3500 characters). The six-character ID is not a password.

Outputs go to ~/Documents/JarvisProjects/ID, outside the Git repository. The model uses local Ollama qwen3.5:9b. Output and tests are untrusted. Only syntax and basic test structure are checked. Inspect before running. No generated code is imported, executed or published. A process restart interrupts an active job. No network service is exposed by this module independently.
