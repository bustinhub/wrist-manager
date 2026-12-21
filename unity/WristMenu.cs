using UnityEngine;
using UnityEngine.XR;

// Standalone in-project XR sample. Add this component to an always-active
// object in a Unity project you control and assign its tracked left hand.
// It does not run in or modify another installed Android application.
public sealed class WristMenu : MonoBehaviour {
    [SerializeField] private Transform leftWrist;
    [SerializeField] private Vector3 offset = new Vector3(0f, 0.10f, 0.08f);
    [SerializeField] private Vector3 rotationOffset = new Vector3(0f, 0f, 0f);
    private GameObject menu;
    private TextMesh toggleLabel;
    private bool xHeld, aHeld, enabledToggle;
    private Material panelMaterial;

    private void Start() {
        if (leftWrist == null) {
            Debug.LogWarning("WristMenu: assign the tracked left hand transform.");
            return;
        }
        menu = new GameObject("Blank Wrist Menu");
        menu.transform.SetParent(leftWrist, false);
        menu.transform.localPosition = offset;
        menu.transform.localRotation = Quaternion.Euler(rotationOffset);
        GameObject panel = GameObject.CreatePrimitive(PrimitiveType.Quad);
        panel.name = "Panel";
        panel.transform.SetParent(menu.transform, false);
        panel.transform.localScale = new Vector3(0.24f, 0.14f, 1f);
        Destroy(panel.GetComponent<Collider>());
        Shader shader = Shader.Find("Universal Render Pipeline/Unlit");
        if (shader == null) shader = Shader.Find("Unlit/Color");
        if (shader != null) {
            panelMaterial = new Material(shader);
            Color dark = new Color(0.06f, 0.08f, 0.12f, 1f);
            if (panelMaterial.HasProperty("_BaseColor"))
                panelMaterial.SetColor("_BaseColor", dark);
            if (panelMaterial.HasProperty("_Color"))
                panelMaterial.SetColor("_Color", dark);
            panel.GetComponent<Renderer>().sharedMaterial = panelMaterial;
        }
        MakeText("WRIST MENU", 0.041f, 0.027f);
        toggleLabel = MakeText("Toggle: OFF", -0.002f, 0.023f);
        MakeText("A: toggle   X: close", -0.045f, 0.012f);
        menu.SetActive(false);
    }

    private TextMesh MakeText(string label, float y, float characterSize) {
        GameObject obj = new GameObject(label);
        obj.transform.SetParent(menu.transform, false);
        obj.transform.localPosition = new Vector3(0f, y, -0.002f);
        TextMesh tm = obj.AddComponent<TextMesh>();
        tm.text = label;
        tm.anchor = TextAnchor.MiddleCenter;
        tm.alignment = TextAlignment.Center;
        tm.fontSize = 64;
        tm.characterSize = characterSize / 6.4f;
        tm.color = Color.white;
        return tm;
    }

    private static bool Primary(XRNode node) {
        InputDevice d = InputDevices.GetDeviceAtXRNode(node);
        return d.TryGetFeatureValue(CommonUsages.primaryButton, out bool down) && down;
    }

    private void Update() {
        if (menu == null) return;
        bool x = Primary(XRNode.LeftHand);
        bool a = Primary(XRNode.RightHand);
        if (x && !xHeld) menu.SetActive(!menu.activeSelf);
        if (menu.activeSelf && a && !aHeld) {
            enabledToggle = !enabledToggle;
            toggleLabel.text = enabledToggle ? "Toggle: ON" : "Toggle: OFF";
            toggleLabel.color = enabledToggle ? new Color(0.45f, 1f, 0.65f) : Color.white;
        }
        xHeld = x;
        aHeld = a;
    }

    private void OnDisable() {
        if (menu != null) menu.SetActive(false);
        xHeld = aHeld = false;
    }

    private void OnDestroy() {
        if (menu != null) Destroy(menu);
        if (panelMaterial != null) Destroy(panelMaterial);
    }
}
