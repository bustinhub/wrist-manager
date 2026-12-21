using UnityEngine;
using UnityEngine.XR;

// Attach to an object in a Unity project you control. Assign the wrist
// transform and a world-space menu object in the Inspector.
public sealed class WristMenu : MonoBehaviour {
    [SerializeField] private Transform leftWrist;
    [SerializeField] private GameObject menu;
    [SerializeField] private Vector3 offset = new Vector3(0f, 0.08f, 0.06f);
    private bool held;
    private void Start() { if (menu != null) menu.SetActive(false); }
    private void Update() {
        var device = InputDevices.GetDeviceAtXRNode(XRNode.LeftHand);
        bool pressed;
        if (!device.TryGetFeatureValue(CommonUsages.primaryButton, out pressed)) pressed = false;
        if (pressed && !held && menu != null) menu.SetActive(!menu.activeSelf);
        held = pressed;
    }
    private void LateUpdate() {
        if (leftWrist != null && menu != null)
            menu.transform.SetPositionAndRotation(leftWrist.TransformPoint(offset), leftWrist.rotation);
    }
}
