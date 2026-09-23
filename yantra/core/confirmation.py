from abc import ABC, abstractmethod

class ConfirmationProvider(ABC):
    @abstractmethod
    def request_confirmation(self, action_description: str) -> bool:
        """Request explicit confirmation from the user/agent."""
        pass

class CLIConfirmationProvider(ConfirmationProvider):
    def request_confirmation(self, action_description: str) -> bool:
        print(f"\n[CONFIRMATION REQUIRED]: {action_description}")
        while True:
            response = input("Allow this action? (y/n): ").strip().lower()
            if response in ['y', 'yes']:
                return True
            elif response in ['n', 'no']:
                return False
            else:
                print("Invalid response. Please enter 'y' or 'n'.")

class AutoRejectConfirmationProvider(ConfirmationProvider):
    def request_confirmation(self, action_description: str) -> bool:
        return False
