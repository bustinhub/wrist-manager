using System.Reflection;
using System.Numerics;
using MelonLoader;

[assembly: MelonInfo(typeof(BlankWristMenu.Menu), "Blank Wrist Menu", "0.1.4", "Wrist Manager")]

namespace BlankWristMenu;

// A documented MelonMod callback, not a patch or hook. Only creates its own
// inert primitive and reads local XR input/poses. No game-specific APIs.
public sealed class Menu : MelonMod
{
    private Type? devices, node, usages, camera, gameObject, primitive, unityObject, collider, renderer, vector, rotation;
    private object? panel;
    private bool ready, held, visible, failed;
    private int retry;
    private static Type Require(string assembly, string name) =>
        Assembly.Load(assembly).GetType(name, true)!;
    private static object? Get(object? instance, Type type, string name) =>
        type.GetProperty(name, BindingFlags.Public | BindingFlags.Instance | BindingFlags.Static)?.GetValue(instance)
        ?? type.GetField(name, BindingFlags.Public | BindingFlags.Instance | BindingFlags.Static)?.GetValue(instance);
    private static object Read(object instance, string name) =>
        Get(instance, instance.GetType(), name) ?? throw new MissingMemberException(instance.GetType().Name,name);
    private static void Set(object obj,string name,object value) =>
        (obj.GetType().GetProperty(name) ?? throw new MissingMemberException(obj.GetType().Name,name)).SetValue(obj,value);
    private static object? Call(Type t, object? target, string name, params object[] args)
    {
        foreach(var m in t.GetMethods(BindingFlags.Public|BindingFlags.Instance|BindingFlags.Static))
        {
            if(m.Name!=name || m.ContainsGenericParameters || m.IsStatic!=(target==null)) continue;
            var p=m.GetParameters();
            if(p.Length!=args.Length || !p.Select((x,i)=>x.ParameterType.IsInstanceOfType(args[i])).All(x=>x)) continue;
            return m.Invoke(target,args);
        }
        throw new MissingMethodException(t.Name,name);
    }
    private static object? Invoke(object target,string name,params object[] args) => Call(target.GetType(),target,name,args);
    private bool Bind()
    {
        try {
            devices=Require("UnityEngine.XRModule","UnityEngine.XR.InputDevices");
            node=Require("UnityEngine.XRModule","UnityEngine.XR.XRNode");
            usages=Require("UnityEngine.XRModule","UnityEngine.XR.CommonUsages");
            camera=Require("UnityEngine.CoreModule","UnityEngine.Camera");
            gameObject=Require("UnityEngine.CoreModule","UnityEngine.GameObject");
            primitive=Require("UnityEngine.CoreModule","UnityEngine.PrimitiveType");
            unityObject=Require("UnityEngine.CoreModule","UnityEngine.Object");
            renderer=Require("UnityEngine.CoreModule","UnityEngine.Renderer");
            vector=Require("UnityEngine.CoreModule","UnityEngine.Vector3");
            rotation=Require("UnityEngine.CoreModule","UnityEngine.Quaternion");
            collider=Require("UnityEngine.PhysicsModule","UnityEngine.Collider");
            return true;
        } catch { return false; }
    }
    private object? Device(string name) => Call(devices!,null,"GetDeviceAtXRNode",Enum.Parse(node!,name));
    private object? Feature(object? device,string name)
    {
        if(device==null) return null;
        var usage=Get(null,usages!,name);
        if(usage==null) return null;
        foreach(var m in device.GetType().GetMethods())
        {
            var p=m.GetParameters();
            if(m.Name!="TryGetFeatureValue" || m.ContainsGenericParameters || p.Length!=2 ||
                !p[0].ParameterType.IsInstanceOfType(usage) || !p[1].ParameterType.IsByRef) continue;
            var output=p[1].ParameterType.GetElementType()!;
            object?[] args={usage,output.IsValueType?Activator.CreateInstance(output):null};
            if(m.Invoke(device,args) is true) return args[1];
            return null;
        }
        return null;
    }
    private static float F(object o,string name) => Convert.ToSingle(Read(o,name));
    private static Vector3 V(object o) => new(F(o,"x"),F(o,"y"),F(o,"z"));
    private static Quaternion Q(object o) => Quaternion.Normalize(new(F(o,"x"),F(o,"y"),F(o,"z"),F(o,"w")));
    private object UV(Vector3 v) => Activator.CreateInstance(vector!,v.X,v.Y,v.Z)!;
    private object UQ(Quaternion q) => Activator.CreateInstance(rotation!,q.X,q.Y,q.Z,q.W)!;
    private object? Component(object obj,Type t)
    {
        var m=obj.GetType().GetMethods().FirstOrDefault(x=>x.Name=="GetComponent"&&x.IsGenericMethodDefinition&&x.GetGenericArguments().Length==1&&x.GetParameters().Length==0);
        if(m==null)throw new MissingMethodException("GetComponent<T>");
        return m.MakeGenericMethod(t).Invoke(obj,null);
    }
    private void Show(bool value) {if(panel!=null)Invoke(panel,"SetActive",value);}
    private void Create()
    {
        panel=Call(gameObject!,null,"CreatePrimitive",Enum.Parse(primitive!,"Cube"))
            ?? throw new InvalidOperationException("Cannot create panel");
        Show(false);
        // Fail closed if the primitive's collider cannot be disabled.
        var c=Component(panel,collider!)??throw new InvalidOperationException("Cannot verify collider");
        Set(c,"enabled",false);
        var t=Read(panel,"transform");
        Set(t,"localScale",UV(new Vector3(.20f,.12f,.004f)));
        Set(panel,"name","BlankWristMenu.LocalPanel");
        try {
            var r=Component(panel,renderer!);
            if(r!=null) {
                var material=Read(r,"material");
                var color=Require("UnityEngine.CoreModule","UnityEngine.Color");
                Set(material,"color",Activator.CreateInstance(color,.08f,.10f,.14f,1f)!);
            }
        } catch { /* Default material is acceptable. */ }
    }
    public override void OnUpdate()
    {
        if(failed)return;
        try {
            if(!ready) {
                if(++retry%120!=1)return;
                ready=Bind();
                if(!ready)return;
            }
            var left=Device("LeftHand");
            var pressed=Feature(left,"primaryButton");
            if(pressed is not bool down){Show(false);return;}
            if(down&&!held)visible=!visible;
            held=down;
            if(!visible){Show(false);return;}
            var head=Device("CenterEye");
            var hp=Feature(head,"devicePosition");
            var hr=Feature(head,"deviceRotation");
            var lp=Feature(left,"devicePosition");
            var cam=Get(null,camera!,"main");
            if(hp==null||hr==null||lp==null||cam==null){Show(false);return;}
            var ct=Read(cam,"transform");
            var cp=V(Read(ct,"position"));
            var cr=Q(Read(ct,"rotation"));
            var origin=Quaternion.Normalize(cr*Quaternion.Inverse(Q(hr)));
            var p=cp+Vector3.Transform(V(lp)-V(hp),origin)+Vector3.Transform(new Vector3(0,.085f,0),cr);
            if(!float.IsFinite(p.X)||!float.IsFinite(p.Y)||!float.IsFinite(p.Z)){Show(false);return;}
            if(panel==null)Create();
            Invoke(Read(panel!,"transform"),"SetPositionAndRotation",UV(p),UQ(cr));
            Show(true);
        } catch(Exception e) {
            failed=true;
            try {Show(false);}catch{}
            LoggerInstance.Warning("Blank wrist panel unavailable: "+e.GetBaseException().Message);
        }
    }
    public override void OnSceneWasLoaded(int buildIndex,string sceneName)
    {
        try {Show(false); if(panel!=null)Call(unityObject!,null,"Destroy",panel);}catch{}
        panel=null;visible=false;held=false;
    }
    public override void OnDeinitializeMelon()
    {
        try {Show(false);if(panel!=null)Call(unityObject!,null,"Destroy",panel);}catch{}
        panel=null;
    }
}
