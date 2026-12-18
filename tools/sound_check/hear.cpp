#include <unistd.h>
// stdin: lines "key\tpath.f32"; stdout: "key\ttext"
#include "whisper.h"
#include <cstdio>
#include <fstream>
#include <iostream>
#include <string>
#include <vector>
static void quiet(enum ggml_log_level, const char*, void*){}
int main(int c,char**v){
  whisper_log_set(quiet,nullptr);
  auto cp=whisper_context_default_params();
  auto*ctx=whisper_init_from_file_with_params(v[1],cp);
  if(!ctx){fprintf(stderr,"no model\n");return 1;}
  std::string l;
  while(std::getline(std::cin,l)){
    auto t=l.find('\t');std::string k=l.substr(0,t),p=l.substr(t+1);
    std::ifstream f(p,std::ios::binary|std::ios::ate);size_t n=f.tellg()/4;f.seekg(0);
    const int pad=4800;std::vector<float>w(n+2*pad,0.f);f.read((char*)(w.data()+pad),n*4);
    while(w.size()<17600)w.push_back(0.f);
    auto q=whisper_full_default_params(WHISPER_SAMPLING_BEAM_SEARCH);
    q.language="ar";q.n_threads=4;q.no_context=true;q.print_progress=false;q.print_realtime=false;q.print_special=false;q.print_timestamps=false;q.beam_search.beam_size=5;
    std::string s;
    if(whisper_full(ctx,q,w.data(),w.size()))s="<fail>";
    else for(int i=0;i<whisper_full_n_segments(ctx);i++)s+=whisper_full_get_segment_text(ctx,i);
    for(char&x:s)if(x=='\n'||x=='\t')x=' ';
    printf("%s\t%s\n",k.c_str(),s.c_str());fflush(stdout);
  }
  fflush(stdout); whisper_free(ctx); _exit(0);
}
