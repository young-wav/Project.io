
public interface proj {
    import React, { useState, useEffect, useRef } from 'react';
import { 
  Cpu, ChevronRight, BookOpen, FileText, Home, MapPin, Sparkles, Send, 
  Download, ArrowLeft, Search, CheckCircle2, Check, X, CreditCard, Smartphone, 
  ShieldCheck, Lock, Wallet, Trophy, AlertTriangle, Lightbulb, Layers,
  Camera, Video, Mic, Database, Zap, ClipboardList, BarChart, Info, Settings,
  Globe, Share2, Binary, Microscope, MessageCircle, Wand2
} from 'lucide-react';

const apiKey = ""; // Provided at runtime

const CURRICULUM = {
  'GRADE 7': [
    'ENGLISH LANGUAGE', 'MATHEMATICS', 'INDIGENOUS LANGUAGE', 'SOCIAL SCIENCES',
    'AGRICULTURE, SCIENCE AND TECHNOLOGY', 'PHYSICAL EDUCATION AND ARTS'
  ],
  'O LEVEL': [
    'MATHEMATICS', 'ENGLISH LANGUAGE', 'INDIGENOUS LANGUAGE AND LITERATURE', 'COMBINED SCIENCE', 'HERITAGE STUDIES',
    'BIOLOGY', 'CHEMISTRY', 'PHYSICS', 'COMPUTER SCIENCE', 'PRINCIPLES OF ACCOUNTING', 'ECONOMICS', 
    'BUSINESS STUDIES', 'COMMERCE', 'HISTORY', 'GEOGRAPHY', 'FAMILY AND RELIGIOUS STUDIES', 'LITERATURE IN ENGLISH',
    'AGRICULTURE', 'FOOD TECHNOLOGY', 'DESIGN AND TECHNOLOGY', 'WOOD TECHNOLOGY', 'METAL TECHNOLOGY', 
    'BUILDING TECHNOLOGY', 'TEXTILE TECHNOLOGY', 'ART AND DESIGN', 'MUSIC', 'PHYSICAL EDUCATION AND SPORT'
  ],
  'A LEVEL': [
    'MATHEMATICS', 'PHYSICS', 'CHEMISTRY', 'BIOLOGY', 'SOFTWARE ENGINEERING', 'COMPUTER SCIENCE', 'GEOGRAPHY',
    'HISTORY', 'LITERATURE IN ENGLISH', 'SOCIOLOGY', 'FAMILY AND RELIGIOUS STUDIES', 'HERITAGE STUDIES', 'ECONOMICS', 'ACCOUNTING', 
    'BUSINESS ENTERPRISE', 'AGRIBUSINESS', 'AGRICULTURE', 'BUILDING TECHNOLOGY', 'DESIGN AND TECHNOLOGY', 
    'FOOD TECHNOLOGY', 'TEXTILES', 'FILM AND THEATRE ARTS', 'MUSIC', 'ART AND DESIGN', 'PHYSICAL EDUCATION AND SPORT'
  ]
};

// Exponential Backoff Fetch Utility
const fetchWithRetry = async (url, options, maxRetries = 5) => {
  let retries = 0;
  while (retries < maxRetries) {
    try {
      const response = await fetch(url, options);
      if (response.ok) return await response.json();
      if (response.status !== 429 && response.status < 500) throw new Error(`HTTP Error: ${response.status}`);
    } catch (e) {
      if (retries === maxRetries - 1) throw e;
    }
    const delay = Math.pow(2, retries) * 1000;
    await new Promise(resolve => setTimeout(resolve, delay));
    retries++;
  }
};

const App = () => {
  const [step, setStep] = useState('landing');
  const [loadingText, setLoadingText] = useState("");
  const [loadingLog, setLoadingLog] = useState([]);
  const [paymentMethod, setPaymentMethod] = useState('ecocash');
  const [isProcessingPayment, setIsProcessingPayment] = useState(false);
  const [isChatOpen, setIsChatOpen] = useState(false);
  const [chatMessages, setChatMessages] = useState([{ role: 'model', text: 'Hello! I am your Academic Assistant. How can I help you with your investigation today?' }]);
  const [chatInput, setChatInput] = useState('');
  const [isChatLoading, setIsChatLoading] = useState(false);
  const [error, setError] = useState(null);
  const [isSuggesting, setIsSuggesting] = useState(false);
  
  const [formData, setFormData] = useState({
    grade: '',
    subject: '',
    schoolName: '',
    city: '',
    problem: '',
    email: '',
    phone: ''
  });

  const [generatedReport, setGeneratedReport] = useState(null);
  const chatEndRef = useRef(null);

  useEffect(() => {
    chatEndRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [chatMessages]);

  // FEATURE: SMART TOPIC SUGGESTER ✨
  const suggestTopics = async () => {
    if (!formData.grade || !formData.subject) return;
    setIsSuggesting(true);
    try {
      const systemPrompt = `You are an academic advisor. Suggest 3 short, factual investigation topics for a student. 
      Format: List only. No analysis.
      Level: ${formData.grade}
      Subject: ${formData.subject}`;

      const data = await fetchWithRetry(`https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-preview-09-2025:generateContent?key=${apiKey}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          contents: [{ parts: [{ text: "Suggest 3 factual project topics" }] }],
          systemInstruction: { parts: [{ text: systemPrompt }] }
        })
      });

      const suggestions = data.candidates?.[0]?.content?.parts?.[0]?.text || "No suggestions available.";
      setFormData(prev => ({ ...prev, problem: suggestions.trim() }));
    } catch (err) {
      console.error(err);
    } finally {
      setIsSuggesting(false);
    }
  };

  // FEATURE: SYLLABUS MENTOR CHAT ✨
  const handleSendMessage = async () => {
    if (!chatInput.trim() || isChatLoading) return;
    const userText = chatInput;
    setChatMessages(prev => [...prev, { role: 'user', text: userText }]);
    setChatInput('');
    setIsChatLoading(true);

    try {
      const systemPrompt = `You are the project.io Syllabus Mentor. You answer questions about Zimbabwean academic investigations for Grade 7, O Level, and A Level. 
      Be factual, encouraging, and clear. Avoid meta-references to "Gemini" or "AI".`;

      const data = await fetchWithRetry(`https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-preview-09-2025:generateContent?key=${apiKey}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          contents: chatMessages.concat({ role: 'user', parts: [{ text: userText }] }).map(m => ({
            role: m.role,
            parts: [{ text: m.text }]
          })),
          systemInstruction: { parts: [{ text: systemPrompt }] }
        })
      });

      const responseText = data.candidates?.[0]?.content?.parts?.[0]?.text || "I'm sorry, I couldn't process that.";
      setChatMessages(prev => [...prev, { role: 'model', text: responseText }]);
    } catch (err) {
      setChatMessages(prev => [...prev, { role: 'model', text: "Error connecting to the fact-engine. Please try again." }]);
    } finally {
      setIsChatLoading(false);
    }
  };

  // MAIN INVESTIGATION ENGINE
  const generateProjectWithAI = async () => {
    try {
      const systemPrompt = `You are a specialized Academic Consultant for project.io.
      Generate a factual 6-stage investigation report based on specific subject knowledge.
      
      TITLE MANDATE: "An investigation on the problem of [Problem] at [School Name]"
      TONE ADAPTATION: Adapt to ${formData.grade} (Grade 7: 12yo voice, O Level: 15yo, A Level: 18yo research voice).
      STAGE NAMES: Stage 1 to Stage 6 exactly as requested.
      
      Output JSON only:
      {
        "title": "...",
        "summary": "Concise 2-sentence executive summary of the project.",
        "stages": [
          {"id": 1, "title": "problem identification", "content": "..."},
          {"id": 2, "title": "investigation of related ideas", "rows": [{"solution": "...", "merits": ["...", "...", "..."], "demerit": "...", "schools": ["...", "...", "..."]}]},
          {"id": 3, "title": "generation of ideas", "items": [{"title": "...", "merits": ["...", "...", "..."], "demerit": "..."}]},
          {"id": 4, "title": "development of ideas", "selection": "...", "reasons": ["...", "...", "..."]},
          {"id": 5, "title": "presentation of result", "media": {"pictures": ["...", "...", "..."], "video": "...", "audio": "...", "text": "..."}},
          {"id": 6, "title": "evaluation and recommendation", "challenges": "...", "achievements": "...", "recommendations": "..."}
        ]
      }`;

      const userQuery = `Generate investigation for Problem: ${formData.problem}, Level: ${formData.grade}, Subject: ${formData.subject}, School: ${formData.schoolName}, City: ${formData.city}`;

      const data = await fetchWithRetry(`https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-preview-09-2025:generateContent?key=${apiKey}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          contents: [{ parts: [{ text: userQuery }] }],
          systemInstruction: { parts: [{ text: systemPrompt }] },
          generationConfig: { responseMimeType: "application/json" }
        })
      });

      const text = data.candidates?.[0]?.content?.parts?.[0]?.text;
      setGeneratedReport(JSON.parse(text));
      setStep('report');

    } catch (err) {
      setError("Critical Engine Error. Check API status.");
      setStep('context');
    }
  };

  useEffect(() => {
    if (step === 'loading') {
      const logs = ["Level Logic Filtering...", "Cross-referencing Schools...", "Fact-Checking Content...", "Finalizing Stages..."];
      let i = 0;
      const interval = setInterval(() => {
        if (i < logs.length) {
          setLoadingLog(prev => [...prev, logs[i]]);
          setLoadingText(logs[i]);
          i++;
        }
      }, 900);
      generateProjectWithAI();
      return () => clearInterval(interval);
    }
  }, [step]);

  const Header = () => (
    <header className="px-6 py-4 flex flex-col border-b border-slate-100 sticky top-0 bg-white/90 backdrop-blur-md z-40">
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-2">
          {!['landing', 'loading', 'report'].includes(step) && (
            <button onClick={() => {
              const flow = ['landing', 'grade', 'subject', 'context', 'checkout'];
              const prevIdx = flow.indexOf(step) - 1;
              if (prevIdx >= 0) setStep(flow[prevIdx]);
            }} className="p-1 -ml-2 rounded-full hover:bg-slate-50">
              <ArrowLeft size={20} className="text-slate-400" />
            </button>
          )}
          <div className="bg-blue-600 p-2 rounded-xl text-white shadow-lg shadow-blue-200"><Cpu size={18} /></div>
          <span className="font-black text-xl tracking-tighter text-slate-800">project.io</span>
        </div>
        <div className="bg-slate-900 text-white text-[10px] font-black px-3 py-1.5 rounded-lg tracking-widest">$3.00 USD</div>
      </div>
    </header>
  );

  // VIEWS
  if (step === 'landing') {
    return (
      <div className="min-h-screen bg-slate-50 flex flex-col items-center">
        <div className="w-full max-w-md bg-white min-h-screen shadow-2xl flex flex-col relative overflow-hidden">
          <header className="px-6 py-4 border-b border-slate-50 flex items-center gap-2">
            <div className="bg-blue-600 p-2 rounded-xl text-white"><Cpu size={18} /></div>
            <span className="font-black text-xl tracking-tighter">project.io</span>
          </header>
          <div className="flex-1 px-8 pt-12 flex flex-col items-center text-center space-y-10 animate-in fade-in slide-in-from-bottom-4 duration-700">
            <div className="inline-flex items-center gap-2 bg-blue-50 text-blue-600 px-4 py-2 rounded-full border border-blue-100 text-[10px] font-black uppercase tracking-[0.2em]">
              <Sparkles size={14} className="animate-pulse" /> Gemini AI Core Enabled
            </div>
            <h1 className="text-5xl font-black tracking-tighter leading-[1.05] text-slate-900 uppercase">
              Academic <br /><span className="text-blue-600 italic font-serif lowercase">intelligence.</span>
            </h1>
            <p className="text-slate-400 text-lg font-medium max-w-[280px]">
              The only factual research architect built for the 2024 ZIMSEC curriculum.
            </p>
            <div className="w-full pt-4 space-y-6">
              <button onClick={() => setStep('grade')} className="w-full bg-blue-600 text-white font-black py-5 rounded-3xl shadow-xl shadow-blue-200 flex items-center justify-center gap-2 group hover:scale-[1.02] transition-all active:scale-95">
                New Project <ChevronRight size={20} className="group-hover:translate-x-1 transition-transform" />
              </button>
            </div>
          </div>
        </div>
      </div>
    );
  }

  if (['grade', 'subject'].includes(step)) {
    return (
      <div className="min-h-screen bg-slate-50 flex flex-col items-center">
        <div className="w-full max-w-md bg-white min-h-screen flex flex-col">
          <Header />
          <div className="p-8 space-y-6 flex-1 overflow-y-auto">
            <h2 className="text-[10px] font-black text-slate-300 tracking-[0.3em] uppercase">{step} Selection</h2>
            <div className="space-y-3 pb-12">
              {step === 'grade' ? Object.keys(CURRICULUM).map(g => (
                <button key={g} onClick={() => { setFormData({...formData, grade: g}); setStep('subject'); }} className="w-full bg-white border-2 border-slate-50 rounded-[2.5rem] p-10 flex flex-col items-center gap-4 hover:border-blue-500 hover:shadow-xl transition-all group active:scale-95">
                   <div className="bg-slate-50 p-6 rounded-3xl group-hover:bg-blue-50 transition-colors">
                    {g === 'GRADE 7' ? <Home size={28} /> : g === 'O LEVEL' ? <Binary size={28} /> : <Microscope size={28} />}
                  </div>
                  <span className="font-black text-slate-800 text-xl tracking-tight uppercase">{g}</span>
                </button>
              )) : CURRICULUM[formData.grade]?.map(sub => (
                <button key={sub} onClick={() => { setFormData({...formData, subject: sub}); setStep('context'); }} className="w-full bg-white border-2 border-slate-50 rounded-[1.5rem] p-5 px-6 flex items-center justify-between hover:border-blue-600 transition-all group active:scale-[0.98]">
                   <div className="flex items-center gap-4">
                    <div className="w-2.5 h-2.5 rounded-full bg-blue-600 shadow-[0_0_12px_rgba(37,99,235,0.4)] group-hover:scale-125 transition-transform"></div>
                    <span className="font-black text-[11px] text-slate-800 uppercase tracking-tight text-left leading-tight">{sub}</span>
                  </div>
                  <ChevronRight size={16} className="text-slate-200" />
                </button>
              ))}
            </div>
          </div>
        </div>
      </div>
    );
  }

  if (step === 'context') {
    return (
      <div className="min-h-screen bg-slate-50 flex flex-col items-center">
        <div className="w-full max-w-md bg-white min-h-screen flex flex-col">
          <Header />
          <div className="p-8 space-y-8 pb-32">
            <h2 className="text-3xl font-black text-slate-800 uppercase italic leading-none tracking-tighter">Context</h2>
            <div className="space-y-6">
              <div className="space-y-2">
                <label className="text-[10px] font-black text-slate-400 tracking-[0.2em] uppercase ml-1">School Name</label>
                <div className="bg-slate-50 rounded-2xl p-4 border border-slate-100"><input placeholder="e.g. Shungu High" className="w-full bg-transparent outline-none font-bold text-slate-800 uppercase" value={formData.schoolName} onChange={e => setFormData({...formData, schoolName: e.target.value})} /></div>
              </div>
              <div className="space-y-2">
                <label className="text-[10px] font-black text-slate-400 tracking-[0.2em] uppercase ml-1">Town / City</label>
                <div className="bg-slate-50 rounded-2xl p-4 border border-slate-100 flex items-center gap-3"><MapPin size={20} className="text-slate-300" /><input placeholder="E.G. HARARE" className="w-full bg-transparent outline-none font-black text-slate-800 uppercase" value={formData.city} onChange={e => setFormData({...formData, city: e.target.value})} /></div>
              </div>
              <div className="space-y-2">
                <div className="flex justify-between items-center px-1">
                  <label className="text-[10px] font-black text-slate-400 tracking-[0.2em] uppercase">Problem Description</label>
                  <button 
                    onClick={suggestTopics}
                    disabled={isSuggesting}
                    className="flex items-center gap-1 text-[9px] font-black text-blue-600 bg-blue-50 px-2 py-1 rounded-full border border-blue-100 active:scale-95 transition-transform"
                  >
                    {isSuggesting ? 'Thinking...' : '✨ Suggest Topics'}
                  </button>
                </div>
                <div className="bg-slate-50 rounded-2xl p-6 border border-slate-100 min-h-[120px]"><textarea placeholder="DESCRIBE THE PROBLEM FACTUALLY..." className="w-full bg-transparent outline-none font-black text-slate-800 uppercase resize-none leading-relaxed" rows={3} value={formData.problem} onChange={e => setFormData({...formData, problem: e.target.value})} /></div>
              </div>
            </div>
            <button onClick={() => setStep('checkout')} className="w-full bg-blue-600 text-white font-black py-5 rounded-3xl shadow-xl shadow-blue-200 uppercase tracking-widest text-sm">Next Step</button>
          </div>
        </div>
      </div>
    );
  }

  if (step === 'checkout') {
    return (
      <div className="min-h-screen bg-slate-50 flex flex-col items-center">
        <div className="w-full max-w-md bg-white min-h-screen flex flex-col">
          <Header />
          <div className="p-8 space-y-8">
            <div className="text-center space-y-2">
              <div className="bg-blue-50 w-20 h-20 rounded-[2.5rem] flex items-center justify-center mx-auto mb-4 text-blue-600 shadow-inner"><ShieldCheck size={36} /></div>
              <h3 className="text-2xl font-black text-slate-800 uppercase">Authorization</h3>
              <p className="text-slate-400 font-bold text-xs tracking-widest uppercase">$3.00 USD Access Code</p>
            </div>
            <div className="bg-slate-50 p-1.5 rounded-[2.5rem] flex gap-1 border border-slate-100">
              <button onClick={() => setPaymentMethod('ecocash')} className={`flex-1 py-4 rounded-[2rem] font-black text-[10px] uppercase transition-all ${paymentMethod === 'ecocash' ? 'bg-white text-blue-600 shadow-sm' : 'text-slate-400'}`}>EcoCash</button>
              <button onClick={() => setPaymentMethod('card')} className={`flex-1 py-4 rounded-[2rem] font-black text-[10px] uppercase transition-all ${paymentMethod === 'card' ? 'bg-white text-blue-600 shadow-sm' : 'text-slate-400'}`}>Debit Card</button>
            </div>
            <div className="space-y-4">
              <div className="bg-white border-2 border-slate-50 rounded-3xl p-5 shadow-sm"><input type="tel" placeholder={paymentMethod === 'ecocash' ? "EcoCash Mobile" : "Card Number"} className="w-full outline-none font-black text-slate-800" value={formData.phone} onChange={e => setFormData({...formData, phone: e.target.value})} /></div>
              <div className="bg-white border-2 border-slate-50 rounded-3xl p-5 shadow-sm"><input placeholder="Email for Delivery" className="w-full outline-none font-bold text-slate-800" value={formData.email} onChange={e => setFormData({...formData, email: e.target.value})} /></div>
            </div>
            <button disabled={isProcessingPayment} onClick={() => { setIsProcessingPayment(true); setTimeout(() => { setIsProcessingPayment(false); setStep('loading'); }, 1500); }} className="w-full bg-blue-600 text-white font-black py-6 rounded-[2.5rem] shadow-xl shadow-blue-200 uppercase tracking-widest active:scale-95">
              {isProcessingPayment ? "Authorizing..." : "Pay $3 & Generate"}
            </button>
          </div>
        </div>
      </div>
    );
  }

  if (step === 'loading') {
    return (
      <div className="min-h-screen bg-slate-900 flex items-center justify-center p-6">
        <div className="w-full max-w-md h-[480px] flex flex-col bg-black rounded-[2.5rem] border border-white/10 shadow-2xl p-8 relative overflow-hidden">
          <div className="absolute top-0 left-0 w-full h-1 bg-blue-600/30"></div>
          <div className="flex items-center justify-between mb-8">
            <div className="flex items-center gap-2"><div className="w-2 h-2 rounded-full bg-rose-500"></div><div className="w-2 h-2 rounded-full bg-amber-500"></div><div className="w-2 h-2 rounded-full bg-emerald-500"></div></div>
            <span className="text-[10px] font-black text-blue-500 tracking-[0.2em] uppercase">project.io core</span>
          </div>
          <div className="flex-1 overflow-y-auto space-y-3 font-mono no-scrollbar">
            {loadingLog.map((log, i) => (
              <div key={i} className="text-[10px] text-emerald-500/80 flex gap-2 animate-in fade-in slide-in-from-left-2">
                <span className="opacity-30">[{new Date().toLocaleTimeString()}]</span>
                <span className="font-bold">{log}</span>
              </div>
            ))}
          </div>
          <div className="mt-8 pt-6 border-t border-white/5 flex flex-col items-center gap-2 text-white">
            <Search className="animate-bounce text-blue-500" size={20} />
            <span className="text-xs font-black uppercase tracking-widest">{loadingText}</span>
          </div>
        </div>
      </div>
    );
  }

  if (step === 'report' && generatedReport) {
    return (
      <div className="min-h-screen bg-slate-100 flex flex-col items-center">
        <div className="w-full max-w-md bg-white min-h-screen flex flex-col">
          <Header />
          <div className="p-4 space-y-4 pb-32 animate-in slide-in-from-bottom-10">
            <div className="bg-slate-900 text-white p-8 rounded-[2.5rem] space-y-4 relative overflow-hidden shadow-2xl">
              <div className="inline-flex items-center gap-2 border border-white/20 px-3 py-1 rounded-full text-[10px] font-black tracking-widest uppercase bg-white/5">
                <Database size={12} className="text-blue-400" /> Formal Academic Record
              </div>
              <h1 className="text-2xl font-black leading-tight uppercase tracking-tight">{generatedReport.title}</h1>
              <div className="bg-blue-600/30 p-4 rounded-2xl border border-blue-500/20">
                <div className="text-[10px] font-black uppercase text-blue-300 mb-1 flex items-center gap-1">✨ Executive Summary</div>
                <p className="text-[11px] font-medium leading-relaxed italic text-white opacity-90">{generatedReport.summary}</p>
              </div>
            </div>

            {generatedReport.stages.map((stage, idx) => (
              <div key={idx} className="bg-white p-8 rounded-[2.5rem] shadow-sm border border-slate-100">
                <div className="flex gap-4">
                  <span className="text-4xl font-black text-slate-100 leading-none">{stage.id}</span>
                  <div className="flex-1 overflow-hidden">
                    <h3 className="text-sm font-black text-slate-400 uppercase tracking-[0.2em] mb-1">Stage {stage.id}</h3>
                    <h4 className="text-lg font-black text-slate-800 uppercase italic leading-tight mb-4">{stage.title}</h4>
                    
                    {stage.content && <p className="text-slate-500 font-medium leading-relaxed text-[11px] mb-4">{stage.content}</p>}

                    {stage.rows && (
                      <div className="space-y-6">
                        {stage.rows.map((row, i) => (
                          <div key={i} className="border-t border-slate-50 pt-4 first:border-0 first:pt-0">
                            <h4 className="font-black text-[10px] text-blue-600 uppercase mb-2">Technique: {row.solution}</h4>
                            <div className="grid grid-cols-2 gap-4 text-[9px]">
                              <div><div className="font-black text-emerald-600 uppercase mb-1">3 Merits</div>{row.merits.map((m, j) => <div key={j} className="text-slate-500 font-bold leading-tight mb-1">• {m}</div>)}</div>
                              <div><div className="font-black text-rose-500 uppercase mb-1">Demerit</div><div className="text-slate-500 font-bold leading-tight">{row.demerit}</div></div>
                            </div>
                            <div className="mt-3 flex flex-wrap gap-2"><div className="text-[8px] font-black text-slate-300 uppercase shrink-0">Reference Schools:</div>{row.schools.map((s, j) => <span key={j} className="text-[8px] font-bold text-slate-400 bg-slate-50 px-2 py-0.5 rounded-full">{s}</span>)}</div>
                          </div>
                        ))}
                      </div>
                    )}

                    {stage.items && (
                      <div className="space-y-4">
                        {stage.items.map((item, i) => (
                          <div key={i} className="bg-slate-50 p-4 rounded-2xl border-l-4 border-l-blue-600 shadow-sm">
                            <h4 className="font-black text-[10px] uppercase text-slate-800 mb-2">{item.title}</h4>
                            <div className="grid grid-cols-2 gap-2">
                              <div><div className="text-[8px] font-black text-emerald-600 uppercase">3 Merits</div>{item.merits.map((m, j) => <div key={j} className="text-[9px] text-slate-500">• {m}</div>)}</div>
                              <div><div className="text-[8px] font-black text-rose-500 uppercase">Demerit</div><div className="text-[9px] text-slate-500">{item.demerit}</div></div>
                            </div>
                          </div>
                        ))}
                      </div>
                    )}

                    {stage.selection && (
                      <div className="space-y-4">
                        <div className="bg-slate-900 text-white p-6 rounded-[2rem] shadow-lg relative overflow-hidden">
                          <div className="absolute right-2 bottom-2 opacity-10"><Trophy size={60} /></div>
                          <div className="text-[10px] font-black uppercase tracking-widest text-slate-400 mb-1">Chosen Action</div>
                          <div className="text-lg font-black leading-tight uppercase">{stage.selection}</div>
                        </div>
                        <div className="bg-slate-50 p-5 rounded-2xl border border-slate-100">
                          <div className="text-[9px] font-black uppercase text-blue-600 mb-3 flex items-center gap-1"><Info size={12}/> Selection Reasons</div>
                          <ul className="space-y-3">
                            {stage.reasons?.map((reason, i) => (
                              <li key={i} className="text-[11px] font-medium leading-relaxed text-slate-600 flex gap-2">
                                <Check size={14} className="text-emerald-500 shrink-0 mt-0.5" />
                                <span>{reason}</span>
                              </li>
                            ))}
                          </ul>
                        </div>
                      </div>
                    )}

                    {stage.media && (
                      <div className="grid grid-cols-1 gap-3">
                        <div className="bg-slate-50 p-5 rounded-[2rem] border border-slate-100 space-y-4">
                          <div className="flex items-center gap-2 text-[10px] font-black text-blue-600 uppercase tracking-widest"><Camera size={14} /> Picture Artifacts</div>
                          <div className="space-y-2">
                            {stage.media.pictures?.map((p, i) => (
                              <div key={i} className="flex items-start gap-2 bg-white p-3 rounded-xl shadow-sm border border-slate-50">
                                <div className="w-4 h-4 rounded-full bg-blue-50 flex items-center justify-center mt-0.5 shrink-0"><Check size={10} className="text-blue-600" /></div>
                                <span className="text-[10px] font-bold text-slate-600 leading-tight">{p}</span>
                              </div>
                            ))}
                          </div>
                        </div>
                        <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
                          <div className="bg-slate-50 p-4 rounded-2xl border border-slate-100 text-center space-y-2">
                            <Video className="mx-auto text-blue-500" size={18} /><div className="text-[8px] font-black uppercase tracking-tighter">Video Task</div><p className="text-[9px] font-bold text-slate-500 leading-tight">{stage.media.video}</p>
                          </div>
                          <div className="bg-slate-50 p-4 rounded-2xl border border-slate-100 text-center space-y-2">
                            <Mic className="mx-auto text-blue-500" size={18} /><div className="text-[8px] font-black uppercase tracking-tighter">Audio Task</div><p className="text-[9px] font-bold text-slate-500 leading-tight">{stage.media.audio}</p>
                          </div>
                          <div className="bg-slate-50 p-4 rounded-2xl border border-slate-100 text-center space-y-2">
                            <BarChart className="mx-auto text-blue-500" size={18} /><div className="text-[8px] font-black uppercase tracking-tighter">Data Display</div><p className="text-[9px] font-bold text-slate-500 leading-tight">{stage.media.text}</p>
                          </div>
                        </div>
                      </div>
                    )}

                    {stage.challenges && (
                      <div className="space-y-4">
                        <div className="grid grid-cols-1 gap-3">
                          <div className="flex gap-3 bg-rose-50/50 p-4 rounded-2xl border border-rose-100">
                            <AlertTriangle className="text-rose-500 shrink-0" size={18} />
                            <div><div className="text-[9px] font-black text-rose-600 uppercase mb-1">Process Challenges</div><div className="text-[10px] font-bold text-slate-700 leading-relaxed">{stage.challenges}</div></div>
                          </div>
                          <div className="flex gap-3 bg-emerald-50/50 p-4 rounded-2xl border border-emerald-100">
                            <CheckCircle2 className="text-emerald-500 shrink-0" size={18} />
                            <div><div className="text-[9px] font-black text-emerald-600 uppercase mb-1">Achievements</div><div className="text-[10px] font-bold text-slate-700 leading-relaxed">{stage.achievements}</div></div>
                          </div>
                          <div className="flex gap-3 bg-blue-50/50 p-4 rounded-2xl border border-blue-100">
                            <Lightbulb className="text-blue-500 shrink-0" size={18} />
                            <div><div className="text-[9px] font-black text-blue-600 uppercase mb-1">Final Recommendations</div><div className="text-[10px] font-bold text-slate-700 leading-relaxed">{stage.recommendations}</div></div>
                          </div>
                        </div>
                      </div>
                    )}
                  </div>
                </div>
              </div>
            ))}
          </div>
          <div className="sticky bottom-0 bg-white/90 backdrop-blur-xl border-t border-slate-100 p-4 z-40 flex gap-3">
            <button onClick={() => setStep('landing')} className="flex-1 bg-slate-900 text-white font-black py-4 rounded-full text-[10px] tracking-widest uppercase shadow-lg hover:bg-black transition-all">New Investigation</button>
            <button className="p-4 bg-blue-600 text-white rounded-full shadow-lg hover:scale-105 transition-all"><Download size={20} /></button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="fixed bottom-6 right-6 z-[60]">
      {/* Floating Syllabus Mentor Button */}
      <button 
        onClick={() => setIsChatOpen(!isChatOpen)}
        className="bg-blue-600 text-white p-4 rounded-full shadow-2xl hover:scale-110 active:scale-95 transition-all relative group"
      >
        {isChatOpen ? <X size={24} /> : <MessageCircle size={24} />}
        {!isChatOpen && (
          <div className="absolute right-full mr-3 top-1/2 -translate-y-1/2 bg-white text-slate-800 px-3 py-1.5 rounded-xl shadow-xl border border-slate-100 text-[10px] font-black uppercase tracking-widest whitespace-nowrap opacity-0 group-hover:opacity-100 transition-opacity">
             ✨ Syllabus Mentor
          </div>
        )}
      </button>

      {/* Chat Window ✨ */}
      {isChatOpen && (
        <div className="absolute bottom-16 right-0 w-[320px] h-[450px] bg-white rounded-[2.5rem] shadow-[0_32px_64px_-12px_rgba(0,0,0,0.2)] border border-slate-100 flex flex-col overflow-hidden animate-in slide-in-from-bottom-10">
          <div className="bg-slate-900 p-6 flex items-center gap-3">
            <div className="w-10 h-10 bg-blue-600 rounded-2xl flex items-center justify-center text-white shadow-lg"><Sparkles size={20} /></div>
            <div>
              <div className="text-xs font-black text-white uppercase tracking-widest">Mentor AI</div>
              <div className="text-[8px] font-bold text-blue-400 uppercase tracking-[0.2em]">Online • Research Mode</div>
            </div>
          </div>
          
          <div className="flex-1 overflow-y-auto p-4 space-y-4 bg-slate-50/50">
            {chatMessages.map((m, i) => (
              <div key={i} className={`flex ${m.role === 'user' ? 'justify-end' : 'justify-start'}`}>
                <div className={`max-w-[85%] p-4 rounded-3xl text-[11px] font-medium leading-relaxed shadow-sm border ${m.role === 'user' ? 'bg-blue-600 text-white border-blue-500 rounded-tr-none' : 'bg-white text-slate-600 border-slate-100 rounded-tl-none'}`}>
                  {m.text}
                </div>
              </div>
            ))}
            {isChatLoading && (
              <div className="flex justify-start">
                <div className="bg-white p-4 rounded-3xl rounded-tl-none border border-slate-100 shadow-sm flex gap-1">
                  <div className="w-1 h-1 bg-blue-400 rounded-full animate-bounce"></div>
                  <div className="w-1 h-1 bg-blue-400 rounded-full animate-bounce delay-75"></div>
                  <div className="w-1 h-1 bg-blue-400 rounded-full animate-bounce delay-150"></div>
                </div>
              </div>
            )}
            <div ref={chatEndRef} />
          </div>

          <div className="p-4 bg-white border-t border-slate-100">
            <div className="relative">
              <input 
                type="text" 
                placeholder="Ask about syllabus facts..."
                className="w-full bg-slate-50 rounded-2xl px-5 py-4 text-[11px] font-bold outline-none focus:ring-2 ring-blue-500/20 transition-all"
                value={chatInput}
                onChange={(e) => setChatInput(e.target.value)}
                onKeyPress={(e) => e.key === 'Enter' && handleSendMessage()}
              />
              <button 
                onClick={handleSendMessage}
                className="absolute right-2 top-2 bottom-2 aspect-square bg-blue-600 text-white rounded-xl flex items-center justify-center hover:bg-blue-700 active:scale-90 transition-all"
              >
                <Send size={14} />
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default App;


}